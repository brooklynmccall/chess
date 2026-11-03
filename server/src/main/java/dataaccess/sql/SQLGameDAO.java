package dataaccess.sql;

import chess.ChessGame;
import com.google.gson.Gson;
import dataaccess.DataAccessException;
import dataaccess.DatabaseManager;
import dataaccess.GameDAO;
import model.GameData;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SQLGameDAO implements GameDAO {

    private int nextGameID = 1;

    @Override
    public GameData getGame(int gameID) {
        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("SELECT gameID, whiteUsername, blackUsername, gameName, game FROM games WHERE gameID=?")) {
                preparedStatement.setInt(1, gameID);
                try (var rs = preparedStatement.executeQuery()) {
                    if (rs.next()) {
                        int new_gameID = rs.getInt("gameID");
                        String whiteUsername = rs.getString("whiteUsername");
                        String blackUsername = rs.getString("blackUsername");
                        String gameName = rs.getString("gameName");
                        String json = rs.getString("game");
                        ChessGame game = new Gson().fromJson(json, ChessGame.class);

                        return new GameData(new_gameID, whiteUsername, blackUsername, gameName, game);
                    }
                }
            }
        } catch (DataAccessException | SQLException e) {
            return null;
        }
        return null;
    }

    @Override
    public GameData createGame(String gameName) {
        ChessGame chessGame = new ChessGame();
        GameData gameData = new GameData(nextGameID, null, null, gameName, chessGame);
        String stringGame = new Gson().toJson(chessGame);
        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("INSERT INTO games (gameID, whiteUsername, blackUsername, gameName, game) VALUES(?, ?, ?, ?, ?)")) {
                preparedStatement.setInt(1, nextGameID);
                preparedStatement.setString(2, null);
                preparedStatement.setString(3, null);
                preparedStatement.setString(4, gameName);
                preparedStatement.setString(5, stringGame);

                nextGameID++;

                preparedStatement.executeUpdate();

                return gameData;
            }
        } catch (DataAccessException | SQLException e) {
            return null;
        }
    }

    @Override
    public GameData[] listGames() {
        List<GameData> games = new ArrayList<GameData>();

        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("SELECT gameID, whiteUsername, blackUsername, gameName, game FROM games")) {
                try (var rs = preparedStatement.executeQuery()) {
                    while (rs.next()) {
                        int new_gameID = rs.getInt("gameID");
                        String whiteUsername = rs.getString("whiteUsername");
                        String blackUsername = rs.getString("blackUsername");
                        String gameName = rs.getString("whiteUsername");
                        String json = rs.getString("game");
                        ChessGame game = new Gson().fromJson(json, ChessGame.class);

                        games.add(new GameData(new_gameID, whiteUsername, blackUsername, gameName, game));
                    }
                }
            }
            return games.toArray(new GameData[0]);
        } catch (DataAccessException | SQLException e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    @Override
    public GameData updateGame(int gameID, GameData newData) {
        String stringGame = new Gson().toJson(newData.game());
        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("UPDATE games SET whiteUsername=?, blackUsername=?, gameName=?, game=? WHERE gameID=?")) {
                preparedStatement.setString(1, newData.whiteUsername());
                preparedStatement.setString(2, newData.blackUsername());
                preparedStatement.setString(3, newData.gameName());
                preparedStatement.setString(4, stringGame);
                preparedStatement.setInt(5, gameID);

                preparedStatement.executeUpdate();

                return getGame(gameID);
            }
        } catch (DataAccessException | SQLException e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    @Override
    public void clearGames() {
        try {
            Connection conn = DatabaseManager.getConnection();

            try (var preparedStatement = conn.prepareStatement("DELETE FROM games")) {
                preparedStatement.executeUpdate();
            }
        } catch (DataAccessException | SQLException e) {
            System.out.println(e.getMessage());
        }
    }
}
