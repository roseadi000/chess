package handler;

import io.javalin.websocket.WsConnectContext;
import org.eclipse.jetty.websocket.api.Session;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConnectionManager {

    private Map<Integer, List<Connection>> connections = new HashMap<>();

    public void addConnection(Connection connection, int gameID) {
        List<Connection> sessions = connections.get(gameID);

        if (sessions == null) {
            connections.put(gameID, new ArrayList<>(List.of(connection)));
        }
        else {
            sessions.add(connection);
        }
    }

    public void removeConnection(Connection connection, int gameID) {
        List<Connection> listofConnections = connections.get(gameID);

        listofConnections.remove(connection);

    }

    public void broadcastAll(int gameID, Connection exclude, String message) {
       List<Connection> connectionList = connections.get(gameID);

       if(connectionList == null) {
           return;
       }

        for(Connection connection : connectionList) {
            if(connection.equals(exclude)) {
                continue;
            }
            if(!connection.isOpen()) {
                removeConnection(connection, gameID);
            }

            broadcastOne(gameID, connection, message);
        }
    }

    public void broadcastAll(int gameID, String message) {
        broadcastAll(gameID, null, message);
    }

    public void broadcastOne(int gameID, Connection connection, String message) {
        try {
            connection.send(message);
        } catch (IOException e) {
            removeConnection(connection, gameID);
        }
    }
}
