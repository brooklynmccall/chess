package service;

import dataaccess.*;
import dataaccess.memory.MemoryAuthDAO;
import dataaccess.memory.MemoryGameDAO;
import dataaccess.memory.MemoryUserDAO;
import org.junit.jupiter.api.Test;
import service.request.CreateGameRequest;
import service.request.RegisterRequest;
import service.result.CreateGameResult;
import service.result.RegisterResult;

import static org.junit.jupiter.api.Assertions.*;

public class ClearTest {

    static UserDAO userDAO = new MemoryUserDAO();
    static AuthDAO authDAO = new MemoryAuthDAO();
    static GameDAO gameDAO = new MemoryGameDAO();

    static final ClearService CLEAR_SERVICE = new ClearService(userDAO, authDAO, gameDAO);
    static final RegisterService REGISTER_SERVICE = new RegisterService(userDAO, authDAO);
    static final CreateGameService CREATE_GAME_SERVICE = new CreateGameService(authDAO, gameDAO);

    RegisterResult[] setup() throws DataAccessException, BadRequestException, AlreadyTakenException {
        CLEAR_SERVICE.clear();
        RegisterRequest harryRequest = new RegisterRequest("hpotter", "jameslilyharry", "harry.potter@hogwarts.edu");
        RegisterRequest hermioneRequest = new RegisterRequest("hgranger", "spew4ever", "hermione.granger@hogwarts.edu");
        RegisterRequest ronRequest = new RegisterRequest("rweasley", "chudleycannonsRgr8", "ron.weasley@hogwarts.edu");

        RegisterResult harryResult = REGISTER_SERVICE.register(harryRequest);
        RegisterResult hermioneResult = REGISTER_SERVICE.register(hermioneRequest);
        RegisterResult ronResult = REGISTER_SERVICE.register(ronRequest);

        CLEAR_SERVICE.clear();

        RegisterResult[] results  = new RegisterResult[3];
        results[0] = harryResult;
        results[1] = hermioneResult;
        results[2] = ronResult;
        return results;
    }

    @Test
    void clearUsersSuccess() throws AlreadyTakenException, BadRequestException, DataAccessException {
        setup();

        assertNull(userDAO.getUser("hpotter"));
        assertNull(userDAO.getUser("hgranger"));
        assertNull(userDAO.getUser("rweasley"));

    }

    @Test
    void clearAuthSuccess() throws AlreadyTakenException, BadRequestException, DataAccessException {
        RegisterResult[] results  = setup();

        assertNull(authDAO.getAuth(results[0].authToken()));
        assertNull(authDAO.getAuth(results[1].authToken()));
        assertNull(authDAO.getAuth(results[2].authToken()));

    }

    @Test
    void clearGamesSuccess() throws DataAccessException, AlreadyTakenException, BadRequestException, UnauthorizedException {
        RegisterRequest dracoRequest = new RegisterRequest("dmalfoy", "pottermustdie", "draco.malfoy@hogwarts.edu");
        RegisterResult draco = REGISTER_SERVICE.register(dracoRequest);
        String authToken = draco.authToken();

        CreateGameRequest gameRequest = new CreateGameRequest(authToken, "Wizard's Chess");
        CreateGameResult gameResult = CREATE_GAME_SERVICE.createGame(gameRequest);

        CLEAR_SERVICE.clear();
        assertNull(gameDAO.getGame(gameResult.gameID()));

    }

}
