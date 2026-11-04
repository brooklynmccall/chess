package dataaccess.sql;

import chess.ChessGame;
import dataaccess.*;
import model.GameData;
import org.junit.jupiter.api.Test;
import service.ClearService;
import service.CreateGameService;
import service.JoinGameService;
import service.RegisterService;
import service.request.CreateGameRequest;
import service.request.JoinGameRequest;
import service.request.RegisterRequest;
import service.result.RegisterResult;

import static org.junit.jupiter.api.Assertions.*;

public class JoinGameTest {
    static UserDAO userDAO = new SQLUserDAO();
    static AuthDAO authDAO = new SQLAuthDAO();
    static GameDAO gameDAO = new SQLGameDAO();

    static final ClearService CLEAR_SERVICE = new ClearService(userDAO, authDAO, gameDAO);
    static final RegisterService REGISTER_SERVICE = new RegisterService(userDAO, authDAO);
    static final CreateGameService CREATE_GAME_SERVICE = new CreateGameService(authDAO, gameDAO);
    static final JoinGameService JOIN_GAME_SERVICE = new JoinGameService(authDAO, gameDAO);

    void clear() throws DataAccessException {
        CLEAR_SERVICE.clear();
    }

    @Test
    void testJoinGameSuccess() throws DataAccessException, AlreadyTakenException, BadRequestException, UnauthorizedException {
        clear();
        RegisterRequest harryRequest = new RegisterRequest("hpotter", "jameslilyharry", "harry.potter@hogwarts.edu");
        RegisterResult harryResult = REGISTER_SERVICE.register(harryRequest);
        String authToken = harryResult.authToken();

        CreateGameRequest gameRequest = new CreateGameRequest(authToken, "Wizard's Chess");
        int gameID = CREATE_GAME_SERVICE.createGame(gameRequest);

        assertDoesNotThrow(() -> JOIN_GAME_SERVICE.joinGame(new JoinGameRequest(authToken, ChessGame.TeamColor.WHITE, gameID)));
        GameData actual = gameDAO.getGame(gameID);
        GameData expected = new GameData(gameID, "hpotter", null, "Wizard's Chess", actual.game());

        assertEquals(expected, actual);

    }

    @Test
    void testJoinGameFailure() throws DataAccessException, AlreadyTakenException, BadRequestException, UnauthorizedException {
        clear();
        RegisterRequest harryRequest = new RegisterRequest("hpotter", "jameslilyharry", "harry.potter@hogwarts.edu");
        RegisterResult harryResult = REGISTER_SERVICE.register(harryRequest);
        String harryAuthToken = harryResult.authToken();

        CreateGameRequest gameRequest = new CreateGameRequest(harryAuthToken, "Wizard's Chess");
        int gameID = CREATE_GAME_SERVICE.createGame(gameRequest);
        JOIN_GAME_SERVICE.joinGame(new JoinGameRequest(harryAuthToken, ChessGame.TeamColor.WHITE, gameID));

        RegisterRequest hermioneRequest = new RegisterRequest("hgranger", "spew4ever", "hermione.granger@hogwarts.edu");
        RegisterResult hermioneResult = REGISTER_SERVICE.register(hermioneRequest);
        String hermioneAuthToken = hermioneResult.authToken();

        assertThrows(AlreadyTakenException.class, () ->
                JOIN_GAME_SERVICE.joinGame(new JoinGameRequest(hermioneAuthToken, ChessGame.TeamColor.WHITE, gameID)));
        GameData actual = gameDAO.getGame(gameID);
        GameData expected = new GameData(gameID, "hpotter", null, "Wizard's Chess", actual.game());
        assert(expected.equals(actual));

    }

}
