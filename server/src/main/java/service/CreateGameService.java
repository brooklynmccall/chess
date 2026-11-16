package service;

import dataaccess.*;
import model.AuthData;
import model.GameData;
import service.request.CreateGameRequest;
import service.result.CreateGameResult;

public class CreateGameService {

    private final AuthDAO authDAO;
    private final GameDAO gameDAO;

    public CreateGameService(AuthDAO authDAO, GameDAO gameDAO) {
        this.authDAO = authDAO;
        this.gameDAO = gameDAO;
    }

    public CreateGameResult createGame(CreateGameRequest createGameRequest) throws DataAccessException, BadRequestException, UnauthorizedException {
        try {
            if (createGameRequest.authToken().equals("")
                    || createGameRequest.authToken() == null
                    || createGameRequest.gameName().equals("")
                    || createGameRequest.gameName() == null) {
                throw new BadRequestException("Error: bad request");
            }
            AuthData auth = authDAO.getAuth(createGameRequest.authToken());
            if (auth == null) {
                throw new UnauthorizedException("Error: unauthorized");
            }
            GameData game = gameDAO.createGame(createGameRequest.gameName());

            return new CreateGameResult(game.gameID());
        } catch (DataAccessException e) {
            throw new DataAccessException(e.getMessage());
        }
    }

}
