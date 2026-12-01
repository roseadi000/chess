package handler;

import org.eclipse.jetty.websocket.api.Session;

import java.io.IOException;

public record Connection(Session session) {
    public boolean isOpen() {
        return session.isOpen();
    }

    public void send(String message) throws IOException {
        synchronized (session) {
            session.getRemote().sendString(message);
        }
    }
}
