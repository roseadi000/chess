package client;

import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;

import javax.management.Notification;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

public class WebSocketFacade extends Endpoint {

    public Session session;
    public WebSocketFacade(int port) {
        URI uri;
        try {
            uri = new URI(String.format("ws://localhost:%d/ws", port));
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, uri);

            this.session.addMessageHandler(String.class, message -> {
                Notification notification = new Gson().fromJson(message, Notification.class);
                System.out.println(notification);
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
}
