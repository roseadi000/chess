package handler;

import com.google.gson.Gson;
import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import dataaccess.InvalidAuthException;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsConnectHandler;
import io.javalin.websocket.WsMessageContext;
import model.AuthData;
import service.GameService;
import service.UserService;
import service.WebSocketService;
import websocket.commands.UserGameCommand;

import java.sql.SQLException;

public class WebSocketHandler implements WsConnectHandler {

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

    public void message(WsMessageContext ctx) {
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);

        if(command.getCommandType() == UserGameCommand.CommandType.CONNECT){
            joinGame(command.getAuthToken(), command.getGameID());
        }

    }

    private void joinGame(String authToken, int gameID) {
        try {
            String user = webSocketService.getUser(authToken);
        }
        catch (InvalidAuthException e) {
            System.out.println("Invalid auth"); //change
        }
        catch (Exception e) {
            System.out.println("Error"); //change
        }
    }

}
