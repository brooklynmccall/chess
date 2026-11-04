package service;

import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import dataaccess.UnauthorizedException;
import model.AuthData;
import service.result.ListGamesResult;

public class ListGamesService {

    private final AuthDAO authDAO;
    private final GameDAO gameDAO;

    public ListGamesService(AuthDAO authDAO, GameDAO gameDAO) {
        this.authDAO = authDAO;
        this.gameDAO = gameDAO;
    }

    public ListGamesResult listGames(String authToken) throws DataAccessException, UnauthorizedException {
        try {
            AuthData auth = authDAO.getAuth(authToken);
            if (auth == null) {
                throw new UnauthorizedException("Error: unauthorized");
            }
            return new ListGamesResult(gameDAO.listGames());
        } catch (DataAccessException e) {
            throw new DataAccessException(e.getMessage());
        }
    }

}
