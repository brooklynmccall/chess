package server.websocket;

import chess.*;
import com.google.gson.Gson;
import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import dataaccess.UnauthorizedException;
import io.javalin.websocket.*;
import model.AuthData;
import model.GameData;
import org.eclipse.jetty.websocket.api.Session;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;

public class WebsocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManager connectionManager;
    private final AuthDAO authDAO;
    private final GameDAO gameDAO;

    public WebsocketHandler(ConnectionManager connectionManager, AuthDAO authDAO, GameDAO gameDAO) {
        this.connectionManager = connectionManager;
        this.authDAO = authDAO;
        this.gameDAO = gameDAO;
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        String authToken = command.getAuthToken();
        AuthData auth = validateAuth(authToken);
        if (auth == null) {
            sendErrorMessage(ctx.session, "unauthorized");
            return;
        }
        int gameID = command.getGameID();
        GameData game = validateGame(gameID);
        if (game == null) {
            sendErrorMessage(ctx.session, "game does not exist");
            return;
        }
        var connection = new SessionConnection(auth.username(), ctx.session, command.getGameID());
        switch (command.getCommandType()) {
            case CONNECT -> connect(command, connection, auth.username());
            case MAKE_MOVE -> move(new Gson().fromJson(ctx.message(), MakeMoveCommand.class), connection, auth.username());
            case LEAVE -> leave(connection, auth.username());
            case RESIGN -> resign(connection, auth.authToken());
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
        connectionManager.removeSession(ctx.session);
    }

    private void connect(UserGameCommand command, SessionConnection connection, String username) {
        int gameID = command.getGameID();
        connectionManager.add(gameID, connection);
        try {
            ChessGame.TeamColor color = getColor(username, connection.gameID());
            String message;
            if (color == ChessGame.TeamColor.WHITE) {
                message = String.format("%s joined as the white player.", username);
            } else if (color == ChessGame.TeamColor.BLACK) {
                message = String.format("%s joined as the black player.", username);
            } else {
                message = String.format("%s joined as an observer.", username);
            }
            ChessGame game = gameDAO.getGame(gameID).game();
            sendLoadGameMessage(connection, game);
            var notification = new NotificationMessage(NotificationMessage.ServerMessageType.NOTIFICATION, message);
            connectionManager.broadcastAll(connection.gameID(), notification, connection);
        } catch (DataAccessException | IOException e) {
            System.out.println("Error: connect failed");
        }
    }

    private void leave(SessionConnection connection, String username) {
        try {
            int gameID = connection.gameID();
            GameData oldData = gameDAO.getGame(gameID);
            ChessGame.TeamColor myColor = getColor(username, gameID);
            GameData newData;

            if (myColor == ChessGame.TeamColor.WHITE) {
                newData = new GameData(gameID, null, oldData.blackUsername(), oldData.gameName(), oldData.game());
            } else if (myColor == ChessGame.TeamColor.BLACK) {
                newData = new GameData(gameID, oldData.whiteUsername(), null, oldData.gameName(), oldData.game());
            } else {
                newData = oldData;
            }
            gameDAO.updateGame(gameID, newData);

            boolean leftGame = connectionManager.remove(connection.gameID(), connection);
            if (leftGame) {
                var message = String.format("%s left the game", connection.username());
                var notification = new NotificationMessage(NotificationMessage.ServerMessageType.NOTIFICATION, message);
                connectionManager.broadcastAll(connection.gameID(), notification, connection);
            }
        } catch (DataAccessException e) {
            sendErrorMessage(connection.session(), "Failed to leave.");
        }
    }

    private void resign(SessionConnection connection, String authToken) {
        int gameID = connection.gameID();

        try {
            AuthData auth = authDAO.getAuth(authToken);
            ChessGame.TeamColor myColor = getColor(auth.username(), gameID);
            if (myColor == null) {
                sendErrorMessage(connection.session(), "observers cannot resign.");
                return;
            }

            GameData oldData = gameDAO.getGame(gameID);
            ChessGame game = oldData.game();
            if(game.getOver()) {
                sendErrorMessage(connection.session(), "game is over.");
                return;
            }

            game.setOver(true);
            GameData newData = new GameData(oldData.gameID(), oldData.whiteUsername(), oldData.blackUsername(), oldData.gameName(), game);
            gameDAO.updateGame(gameID, newData);

            var message = String.format("%s resigned the game", connection.username());
            var notification = new NotificationMessage(NotificationMessage.ServerMessageType.NOTIFICATION, message);
            connectionManager.broadcastAll(connection.gameID(), notification);
        } catch (DataAccessException e) {
            sendErrorMessage(connection.session(), "Failed to resign.");
        }
    }

    private void move(MakeMoveCommand command, SessionConnection connection, String username) {
        int gameID = command.getGameID();
        try {
            AuthData auth = authDAO.getAuth(command.getAuthToken());
            ChessGame.TeamColor myColor = getColor(auth.username(), gameID);
            if (myColor == null) {
                sendErrorMessage(connection.session(), "observers cannot move pieces.");
                return;
            }

            GameData oldData = gameDAO.getGame(gameID);
            ChessGame game = oldData.game();
            if(game.getOver()) {
                sendErrorMessage(connection.session(), "game is over.");
                return;
            }

            ChessGame.TeamColor myPieceColor = getPieceColor(command.getMove(), game.getBoard());

            if (myColor != myPieceColor) {
                sendErrorMessage(connection.session(), "you cannot move another player's piece.");
                return;
            }


            game.makeMove(command.getMove());
            GameData newData = new GameData(oldData.gameID(), oldData.whiteUsername(), oldData.blackUsername(), oldData.gameName(), game);
            gameDAO.updateGame(gameID, newData);

            LoadGameMessage loadMessage = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, game);
            connectionManager.broadcastAll(gameID, loadMessage);
            String message = generateMoveMessage(command.getMove(), username);
            NotificationMessage notification = new NotificationMessage(NotificationMessage.ServerMessageType.NOTIFICATION, message);
            connectionManager.broadcastAll(connection.gameID(), notification, connection);

            ChessGame.TeamColor other = getOtherColor(username, gameID);
            if (game.isInCheckmate(other)) {
                String checkmateMessage = other + " is in checkmate.";
                NotificationMessage checkmateNotification = new NotificationMessage(NotificationMessage.ServerMessageType.NOTIFICATION, checkmateMessage);
                connectionManager.broadcastAll(connection.gameID(), checkmateNotification);
                game.setOver(true);
                gameDAO.updateGame(gameID, gameDAO.getGame(gameID));

            } else if (game.isInStalemate(other)) {
                String stalemateMessage = other + " is in stalemate.";
                NotificationMessage stalemateNotification = new NotificationMessage(NotificationMessage.ServerMessageType.NOTIFICATION, stalemateMessage);
                connectionManager.broadcastAll(connection.gameID(), stalemateNotification);
                game.setOver(true);
                gameDAO.updateGame(gameID, gameDAO.getGame(gameID));

            } else if (game.isInCheck(other)) {
                String checkMessage = other + " is in check.";
                NotificationMessage checkNotification = new NotificationMessage(NotificationMessage.ServerMessageType.NOTIFICATION, checkMessage);
                connectionManager.broadcastAll(connection.gameID(), checkNotification);
                gameDAO.updateGame(gameID, gameDAO.getGame(gameID));

            }
        } catch (DataAccessException | InvalidMoveException e) {
            sendErrorMessage(connection.session(), "Failed to make move: " + e.getMessage());
        }
    }

    private void sendErrorMessage(Session session, String message) {
        ErrorMessage error = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, "Error: " + message);
        String json = new Gson().toJson(error);
        try {
            session.getRemote().sendString(json);
        } catch (IOException e) {
            System.out.println("Failed to send message: " + e.getMessage());
        }
    }

    private void sendLoadGameMessage(SessionConnection connection, ChessGame game) throws IOException {
        LoadGameMessage message = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, game);
        String json = new Gson().toJson(message);
        connection.session().getRemote().sendString(json);
    }

    private AuthData validateAuth(String authToken) {
        try {
            AuthData auth = authDAO.getAuth(authToken);
            return auth;
        } catch (DataAccessException e) {
            return null;
        }
    }

    private GameData validateGame(int gameID) {
        try {
            GameData game = gameDAO.getGame(gameID);
            return game;
        } catch (DataAccessException e) {
            return null;
        }
    }

    private ChessGame.TeamColor getPieceColor(ChessMove move, ChessBoard board) {
        ChessPosition start = move.getStartPosition();
        ChessPiece piece = board.getPiece(start);
        return piece.getTeamColor();
    }

    private ChessGame.TeamColor getColor(String username, int gameID) throws DataAccessException {
        GameData game = gameDAO.getGame(gameID);


        if (game.whiteUsername() != null && game.whiteUsername().equals(username)) {
            return ChessGame.TeamColor.WHITE;
        }
        if (game.blackUsername() != null && game.blackUsername().equals(username)) {
            return ChessGame.TeamColor.BLACK;
        }
        return null;
    }

    private ChessGame.TeamColor getOtherColor(String username, int gameID) throws DataAccessException {
        if (getColor(username, gameID) == ChessGame.TeamColor.WHITE) {
            return ChessGame.TeamColor.BLACK;
        } else {
            return ChessGame.TeamColor.WHITE;
        }
    }

    private String generateMoveMessage(ChessMove move, String username) {
        StringBuilder moveMessage = new StringBuilder(username);
        moveMessage.append(" moved their piece from ");

        char startLetter = (char) ('a' + move.getStartPosition().getColumn() - 1);
        moveMessage.append(startLetter);
        moveMessage.append(move.getStartPosition().getRow());

        moveMessage.append(" to ");

        char endLetter = (char) ('a' + move.getEndPosition().getColumn() - 1);
        moveMessage.append(endLetter);
        moveMessage.append(move.getEndPosition().getRow());

        moveMessage.append(".\n");
        return moveMessage.toString();
    }

}