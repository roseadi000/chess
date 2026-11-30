package handler;

import chess.ChessGame;
import com.google.gson.Gson;
import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import dataaccess.InvalidAuthException;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsConnectHandler;
import io.javalin.websocket.WsMessageContext;
import io.javalin.websocket.WsMessageHandler;
import model.AuthData;
import service.GameService;
import service.UserService;
import service.WebSocketService;
import websocket.commands.UserGameCommand;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.sql.SQLException;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler {

    private DataAccess da;
    private WebSocketService webSocketService;

    public WebSocketHandler(DataAccess da) {
        this.da = da;
        this.webSocketService = new WebSocketService(da);
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected!");
        ctx.enableAutomaticPings();
    }

    public void handleMessage(WsMessageContext ctx) {
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);

        if(command.getCommandType() == UserGameCommand.CommandType.CONNECT){
            String msg = joinGame(command.getAuthToken(), command.getGameID());
            try {
                ctx.session.getRemote().sendString(msg);
            } catch (IOException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

    }

    private String joinGame(String authToken, int gameID) {
        try {
            ChessGame game = webSocketService.getGame(authToken, gameID);
            String user = webSocketService.getUser(authToken);

            ServerMessage gameMessage = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, game);

            return new Gson().toJson(gameMessage);
        }
        catch (InvalidAuthException e) {
            return "Invalid auth"; //change
        }
        catch (Exception e) {
            return "Error"; //change
        }
    }

}
