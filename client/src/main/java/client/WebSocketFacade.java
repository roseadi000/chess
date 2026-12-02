package client;

import chess.ChessMove;
import com.google.gson.Gson;
import jakarta.websocket.*;
import org.eclipse.jetty.server.Authentication;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

public class WebSocketFacade extends Endpoint {

    private Session session;
    public WebSocketFacade(int port, ServerMessageObserver observer) {
        URI uri;
        try {
            uri = new URI(String.format("ws://localhost:%d/ws", port));
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, uri);

            this.session.addMessageHandler(String.class, message -> {
                ServerMessage notification = new Gson().fromJson(message, ServerMessage.class);
                var wsMessage = getNotificationType(notification.getServerMessageType(), message);
                observer.notify(wsMessage);
            });

        } catch (URISyntaxException | DeploymentException | IOException e) {
            System.out.println("Connection Error. Please try again later " + e.getMessage());
        }
    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
    }

    public void joinGame(String authToken, int gameID) throws IOException {
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID);
        this.session.getBasicRemote().sendText(new Gson().toJson(command));
    }

    public void leaveGame(String authToken, int gameID) throws IOException {
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID);
        this.session.getBasicRemote().sendText(new Gson().toJson(command));
    }

    public void makeMove(String authToken, int gameID, ChessMove move) throws IOException {
        UserGameCommand command = new MakeMoveCommand(UserGameCommand.CommandType.MAKE_MOVE, authToken, gameID, move);
        this.session.getBasicRemote().sendText(new Gson().toJson(command));
    }

    public void resign(String authToken, int gameID) throws IOException {
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID);
        this.session.getBasicRemote().sendText(new Gson().toJson(command));
    }

    private ServerMessage getNotificationType(ServerMessage.ServerMessageType type, String message) {
        if (type == ServerMessage.ServerMessageType.LOAD_GAME) {
            return new Gson().fromJson(message, LoadGameMessage.class);
        }
        else if (type == ServerMessage.ServerMessageType.NOTIFICATION) {
            return new Gson().fromJson(message, NotificationMessage.class);
        }
        else if(type == ServerMessage.ServerMessageType.ERROR) {
            return new Gson().fromJson(message, ErrorMessage.class);
        }
        else {
            return new Gson().fromJson(message, ServerMessage.class);
        }
    }
}
