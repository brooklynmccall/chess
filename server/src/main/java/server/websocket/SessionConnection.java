package server.websocket;

import java.io.IOException;
import org.eclipse.jetty.websocket.api.Session;

public record SessionConnection(String username, Session session, Integer gameID) {
    public boolean isOpen() {
        return session.isOpen();
    }

    public void send(String message) throws IOException {
        session.getRemote().sendString(message);
    }
}
