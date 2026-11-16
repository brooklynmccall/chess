package dataaccess.sql;

import dataaccess.*;
import org.junit.jupiter.api.Test;
import service.ClearService;
import service.CreateGameService;
import service.RegisterService;
import service.request.CreateGameRequest;
import service.request.RegisterRequest;
import service.result.CreateGameResult;
import service.result.RegisterResult;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class CreateGameTest {

    static UserDAO userDAO = new SQLUserDAO();
    static AuthDAO authDAO = new SQLAuthDAO();
    static GameDAO gameDAO = new SQLGameDAO();

    static final RegisterService REGISTER_SERVICE = new RegisterService(userDAO, authDAO);
    static final CreateGameService CREATE_GAME_SERVICE = new CreateGameService(authDAO, gameDAO);
    static final ClearService CLEAR_SERVICE = new ClearService(userDAO, authDAO, gameDAO);

    void clear() throws DataAccessException {
        CLEAR_SERVICE.clear();
    }

    @Test
    void testCreateGameSuccess() throws DataAccessException, AlreadyTakenException, BadRequestException, UnauthorizedException {
        clear();
        RegisterRequest harryRequest = new RegisterRequest("hpotter", "jameslilyharry", "harry.potter@hogwarts.edu");
        RegisterResult harryResult = REGISTER_SERVICE.register(harryRequest);

        String authToken = harryResult.authToken();

        CreateGameRequest gameRequest = new CreateGameRequest(authToken, "Wizard's Chess");
        CreateGameResult gameResult = CREATE_GAME_SERVICE.createGame(gameRequest);

        assertNotNull(gameDAO.getGame(gameResult.gameID()));

    }

    @Test
    void testCreateGameFail() throws DataAccessException {
        clear();
        CreateGameRequest gameRequest = new CreateGameRequest("This is my magic authToken.", "Wizard's Chess");

        assertThrows(UnauthorizedException.class, () -> CREATE_GAME_SERVICE.createGame(gameRequest));

    }
}
