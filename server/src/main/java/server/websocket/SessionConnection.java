package server.websocket;

import java.io.IOException;
import org.eclipse.jetty.websocket.api.Session;

public record SessionConnection(String username, Session session, Integer gameID) {
    public boolean isOpen() {
        return session.isOpen();
    }

    public void send(String message) throws IOException {
        synchronized (session) {
            session.getRemote().sendString(message);
        }
    }
}
