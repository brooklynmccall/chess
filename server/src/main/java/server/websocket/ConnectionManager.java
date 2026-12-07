package server.websocket;

import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {

    private final Map<Integer, Set<SessionConnection>> gameConnections = new ConcurrentHashMap<>();

    public void add(int gameID, SessionConnection connection) {
        if (gameConnections.containsKey(gameID)) {
            gameConnections.get(gameID).add(connection);
        } else {
            Set<SessionConnection> connections = new HashSet<>();
            connections.add(connection);
            gameConnections.put(gameID, connections);
        }
    }

    public boolean remove(int gameID, SessionConnection connection) {
        return gameConnections.get(gameID).remove(connection);
    }

    public void removeSession(Session session) {
        for (var gameSet : gameConnections.values()) {
            gameSet.removeIf(conn -> conn.session().equals(session));
        }
    }

    public void broadcastAll (int gameID, ServerMessage message) {
        broadcastAll(gameID, message, null);
    }

    public void broadcastAll (int gameID, ServerMessage message, SessionConnection excludeConnection) {
        String msg = message.toJson();
        for (SessionConnection connection : gameConnections.get(gameID)) {
            if (connection.equals(excludeConnection)) {
                continue;
            }
            if (!connection.isOpen()) {
                gameConnections.get(gameID).remove(connection);
                continue;
            }
            try {
                connection.send(msg);
            } catch (IOException ex) {
                gameConnections.get(gameID).remove(connection);
            }
        }
    }

}
