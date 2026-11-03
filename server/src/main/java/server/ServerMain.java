package server;

import chess.*;
import dataaccess.DataAccessException;
import dataaccess.DatabaseManager;

public class ServerMain {
    public static void main(String[] args) {
        try {
            DatabaseManager.createDatabase();

            var port = 8080;
            Server server = new Server();
            server.run(port);

            System.out.println("♕ 240 Chess Server running on port " + port);

        } catch (DataAccessException e) {
            System.err.println("Failed to initialize database: " + e.getMessage());
        }

    }
}