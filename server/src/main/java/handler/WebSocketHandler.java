package handler;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import com.google.gson.Gson;
import dataaccess.DataAccess;
import exceptions.ObserverException;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsConnectHandler;
import io.javalin.websocket.WsMessageContext;
import io.javalin.websocket.WsMessageHandler;
import model.GameData;
import service.WebSocketService;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.*;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler {

    private final DataAccess da;
    private final WebSocketService webSocketService;
    private final ConnectionManager cm;

    public WebSocketHandler(DataAccess da, ConnectionManager cm) {
        this.da = da;
        this.webSocketService = new WebSocketService(da);
        this.cm = cm;
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected!");
        ctx.enableAutomaticPings();
    }

    public void handleMessage(WsMessageContext ctx) {
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);

        if(command.getCommandType() == UserGameCommand.CommandType.CONNECT){
            joinGame(command.getAuthToken(), command.getGameID(), new Connection(ctx.session));
        }
        else if(command.getCommandType() == UserGameCommand.CommandType.LEAVE){
            leaveGame(command.getAuthToken(), command.getGameID(), new Connection(ctx.session));
        }
        else if(command.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE){
            MakeMoveCommand moveCommand = new Gson().fromJson(ctx.message(), MakeMoveCommand.class);
            makeMove(moveCommand.getAuthToken(), moveCommand.getGameID(), new Connection(ctx.session), moveCommand.getMove());
        }
        else if(command.getCommandType() == UserGameCommand.CommandType.RESIGN){
            resign(command.getAuthToken(), command.getGameID(), new Connection(ctx.session));
        }

    }

    private void joinGame(String authToken, int gameID, Connection connection) {
        cm.addConnection(connection, gameID);
        try {
            GameData gameData = webSocketService.getGame(authToken, gameID);
            String user = webSocketService.getUser(authToken);

            ServerMessage gameMessage = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData.game());
            String msg = new Gson().toJson(gameMessage);
            cm.broadcastOne(gameID, connection, msg);

            String notificationMessage = String.format("%s has joined as %s", user, getUserColor(user, gameData));
            NotificationMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, notificationMessage,
                    NotificationMessage.NotificationCase.NORMAL);
            cm.broadcastAll(gameID, connection, new Gson().toJson(notification));
        }
        catch (Exception e) {
            ErrorMessage errorMessage = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, e.getMessage());
            cm.broadcastOne(gameID, connection, new Gson().toJson(errorMessage));
        }
    }

    private void leaveGame(String authToken, int gameID, Connection connection) {
        try{
            String user = webSocketService.getUser(authToken);

            webSocketService.leaveGame(gameID, user);
            cm.removeConnection(connection, gameID);

            String message = String.format("%s has left the game", user);
            ServerMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message,
                    NotificationMessage.NotificationCase.NORMAL);

            cm.broadcastAll(gameID, connection, new Gson().toJson(notification));

        } catch (Exception e) {
            ErrorMessage errorMessage = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, e.getMessage());
            cm.broadcastOne(gameID, connection, new Gson().toJson(errorMessage));
        }
    }

    private void makeMove(String authToken, int gameID, Connection connection, ChessMove move){
        try {
            String user = webSocketService.getUser(authToken);
            GameData gameData = webSocketService.getGame(authToken, gameID);
            String color = getUserColor(user, gameData);

            if(gameData.game().getIsOver()){
                String overMessage = "Error: Invalid move. Game has ended";
                ServerMessage overErrorMessage = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, overMessage);
                cm.broadcastOne(gameID, connection, new Gson().toJson(overErrorMessage));
                return;
            }
            if(color.equals("OBSERVER")){
                String overMessage = "Error: Observers cannot move pieces";
                ServerMessage overErrorMessage = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, overMessage);
                cm.broadcastOne(gameID, connection, new Gson().toJson(overErrorMessage));
                return;
            }
            if(!checkMoveCorrectColor(move, color, gameData)){
                String pieceMessage = String.format("Error: Not your piece. You team is %s", color);
                ServerMessage pieceErrorMessage = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, pieceMessage);
                cm.broadcastOne(gameID, connection, new Gson().toJson(pieceErrorMessage));
                return;
            }
            if(checkForPromotion(move, gameData)){
                if(move.getPromotionPiece() == null){
                    String promotionMessage = "Error: Move requires a promotion. Please enter use 'make_move <start_pos> <end pos> <piece type>";
                    ServerMessage promotionErrorMessage = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, promotionMessage);
                    cm.broadcastOne(gameID, connection, new Gson().toJson(promotionErrorMessage));
                    return;
                }
            }

            webSocketService.makeMove(gameID, move);

            GameData newGameData = webSocketService.getGame(authToken, gameID);
            LoadGameMessage loadGameMessage = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, newGameData.game());
            cm.broadcastAll(gameID, new Gson().toJson(loadGameMessage));

            String movePosStart = getMovePositions(move.getStartPosition());
            String movePosEnd = getMovePositions(move.getEndPosition());
            String notificationMessage = String.format("%s moved %s to %s", user, movePosStart, movePosEnd);
            NotificationMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, notificationMessage,
                    NotificationMessage.NotificationCase.NORMAL);
            cm.broadcastAll(gameID, connection, new Gson().toJson(notification));

            ChessGame.TeamColor teamColor;
            if(color.equals("WHITE")){
                teamColor = ChessGame.TeamColor.BLACK;
            }
            else{
                teamColor = ChessGame.TeamColor.WHITE;
            }
            if(newGameData.game().isInCheckmate(teamColor)){
                webSocketService.completeGame(gameID);

                String checkmateMessage;
                if(teamColor == ChessGame.TeamColor.WHITE){
                    checkmateMessage = String.format("Checkmate! %s wins!", newGameData.whiteUsername());
                }
                else{
                    checkmateMessage = String.format("Checkmate! %s wins!", newGameData.blackUsername());
                }

                ServerMessage checkmateNotification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, checkmateMessage,
                        NotificationMessage.NotificationCase.CHECKMATE);
                cm.broadcastAll(gameID, new Gson().toJson(checkmateNotification));
            }
            else if(newGameData.game().isInStalemate(teamColor)){
                webSocketService.completeGame(gameID);

                String stalemateMessage;
                if(teamColor == ChessGame.TeamColor.WHITE){
                    stalemateMessage = "Stalemate! It's a tie!";
                }
                else{
                    stalemateMessage = "Stalemate! It's a tie!";
                }

                ServerMessage stalemateNotification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, stalemateMessage,
                        NotificationMessage.NotificationCase.STALEMATE);
                cm.broadcastAll(gameID, new Gson().toJson(stalemateNotification));
            }
            else if(newGameData.game().isInCheck(teamColor)){
                String checkMessage;
                if(teamColor == ChessGame.TeamColor.WHITE){
                    checkMessage = String.format("%s is in check!", newGameData.whiteUsername());
                }
                else{
                    checkMessage = String.format("%s is in check!", newGameData.blackUsername());
                }

                ServerMessage checkNotification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, checkMessage,
                        NotificationMessage.NotificationCase.NORMAL);
                cm.broadcastAll(gameID, new Gson().toJson(checkNotification));
            }


        } catch (Exception e) {
            ErrorMessage errorMessage = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, e.getMessage());
            cm.broadcastOne(gameID, connection, new Gson().toJson(errorMessage));
        }
    }

    private void resign(String authToken, int gameID, Connection connection){
        try{
            String user = webSocketService.getUser(authToken);
            GameData gameData = webSocketService.getGame(authToken, gameID);

            if(gameData.game().getIsOver()){
                String overMessage = "Error: Invalid move. Game has ended";
                ServerMessage overErrorMessage = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, overMessage);
                cm.broadcastOne(gameID, connection, new Gson().toJson(overErrorMessage));
                return;
            }

            webSocketService.completeGame(gameID);

            String otherUser = getOtherUser(gameData, user);
            String message = String.format("%s has resigned. %s wins!", user, otherUser);
            ServerMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message,
                    NotificationMessage.NotificationCase.NORMAL);

            cm.broadcastAll(gameID, new Gson().toJson(notification));

        } catch (Exception e) {
            ErrorMessage errorMessage = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, e.getMessage());
            cm.broadcastOne(gameID, connection, new Gson().toJson(errorMessage));
        }
    }

    private String getUserColor(String username, GameData gameData) {
        if(gameData.whiteUsername() != null) {
            if (gameData.whiteUsername().equals(username)) {
                return "WHITE";
            }
        }
        if(gameData.blackUsername() != null) {
            if (gameData.blackUsername().equals(username)) {
                return "BLACK";
            }
        }

        return "OBSERVER";
        }

    private String getMovePositions(ChessPosition pos) {
        if(pos.getColumn() == 1) {
            return String.format("%s%d", "a", pos.getRow());
        }
        else if(pos.getColumn() == 2) {
            return String.format("%s%d", "b", pos.getRow());
        }
        else if(pos.getColumn() == 3) {
            return String.format("%s%d", "c", pos.getRow());
        }
        else if(pos.getColumn() == 4) {
            return String.format("%s%d", "d", pos.getRow());
        }
        else if(pos.getColumn() == 5) {
            return String.format("%s%d", "e", pos.getRow());
        }
        else if(pos.getColumn() == 6) {
            return String.format("%s%d", "f", pos.getRow());
        }
        else if(pos.getColumn() == 7) {
            return String.format("%s%d", "g", pos.getRow());
        }
        else {
            return String.format("%s%d", "f", pos.getRow());
        }
    }

    private String getOtherUser(GameData game, String username) throws ObserverException {
        if(game.whiteUsername().equals(username)){
            return game.blackUsername();
        }
        else if(game.blackUsername().equals(username)){
            return game.whiteUsername();
        }
        else{
            throw new ObserverException("Error: Observers can't resign. To leave the game, use 'leave'");
        }
    }

    private boolean checkMoveCorrectColor(ChessMove move, String color, GameData gameData){
        ChessGame.TeamColor teamColor;
        if(color.equals("WHITE")){
            teamColor = ChessGame.TeamColor.WHITE;
        }
        else{
            teamColor = ChessGame.TeamColor.BLACK;
        }

        ChessPosition pos = new ChessPosition(move.getStartPosition().getRow(), move.getStartPosition().getColumn());
        ChessPiece piece = gameData.game().getBoard().getPiece(pos);

        if(piece.getTeamColor() == teamColor){
            return true;
        }
        else{
            return false;
        }
    }

    private boolean checkForPromotion(ChessMove move, GameData gameData) {
        ChessPosition startPos = new ChessPosition(move.getStartPosition().getRow(), move.getStartPosition().getColumn());
        ChessPosition endPos = new ChessPosition(move.getEndPosition().getRow(), move.getEndPosition().getColumn());
        ChessPiece piece = gameData.game().getBoard().getPiece(startPos);

        if(piece.getPieceType() == ChessPiece.PieceType.PAWN){
            if(endPos.getRow() == 8 && piece.getTeamColor() == ChessGame.TeamColor.WHITE){
                return true;
            }
            else if(endPos.getRow() == 1 && piece.getTeamColor() == ChessGame.TeamColor.BLACK){
                return true;
            }
        }
        return false;
    }
}
