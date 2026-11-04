package dataaccess;

import model.GameData;

public interface GameDAO {

    GameData getGame(int gameID) throws DataAccessException;
    GameData createGame(String gameName) throws DataAccessException;
    GameData[] listGames() throws DataAccessException;
    GameData updateGame(int gameID, GameData newData) throws DataAccessException;
    void clearGames() throws DataAccessException;
}
