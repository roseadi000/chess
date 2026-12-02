package handler;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import com.google.gson.Gson;
import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import dataaccess.InvalidAuthException;
import exceptions.GameNotFoundException;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsConnectHandler;
import io.javalin.websocket.WsMessageContext;
import io.javalin.websocket.WsMessageHandler;
import model.AuthData;
import model.GameData;
import server.Server;
import service.GameService;
import service.UserService;
import service.WebSocketService;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.sql.SQLException;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler {

    private DataAccess da;
    private WebSocketService webSocketService;
    private ConnectionManager cm;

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
            NotificationMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, notificationMessage);
            cm.broadcastAll(gameID, connection, new Gson().toJson(notification));
        }
        catch (InvalidAuthException e) {
        }
        catch (Exception e) {
        }
    }

    private void leaveGame(String authToken, int gameID, Connection connection) {
        try{
            String user = webSocketService.getUser(authToken);

            webSocketService.leaveGame(gameID, user);
            cm.removeConnection(connection, gameID);

            String message = String.format("%s has left the game", user);
            ServerMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);

            cm.broadcastAll(gameID, connection, new Gson().toJson(notification));

        } catch (Exception e) {
        }
    }

    private void makeMove(String authToken, int gameID, Connection connection, ChessMove move){
        try {
            String user = webSocketService.getUser(authToken);

            webSocketService.makeMove(gameID, move);

            GameData gameData = webSocketService.getGame(authToken, gameID);
            LoadGameMessage loadGameMessage = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData.game());
            cm.broadcastAll(gameID, new Gson().toJson(loadGameMessage));

            String movePosStart = getMovePositions(move.getStartPosition());
            String movePosEnd = getMovePositions(move.getEndPosition());
            String notificationMessage = String.format("%s moved %s to %s", user, movePosStart, movePosEnd);
            NotificationMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, notificationMessage);
            cm.broadcastAll(gameID, connection, new Gson().toJson(notification));

            String color = getUserColor(user, gameData);
            ChessGame.TeamColor teamColor;
            if(color.equals("WHITE")){
                teamColor = ChessGame.TeamColor.BLACK;
            }
            else{
                teamColor = ChessGame.TeamColor.WHITE;
            }
            if(gameData.game().isInCheck(teamColor)){
                String checkMessage;
                if(teamColor == ChessGame.TeamColor.WHITE){
                    checkMessage = String.format("%s is in check!", gameData.whiteUsername());
                }
                else{
                    checkMessage = String.format("%s is in check!", gameData.blackUsername());
                }

                ServerMessage checkNotification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, checkMessage);
                cm.broadcastAll(gameID, new Gson().toJson(checkNotification));
            }


        } catch (Exception e) {
        }
    }

    private String getUserColor(String username, GameData gameData) {
        if(gameData.whiteUsername().equals(username)) {
            return "WHITE";
        }
        else if(gameData.blackUsername().equals(username)) {
            return "BLACK";
        }
        else {
            return "OBSERVER";
        }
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

}
