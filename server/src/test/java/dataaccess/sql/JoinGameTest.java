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

    String getHarryAuth() throws DataAccessException, BadRequestException, AlreadyTakenException {
        CLEAR_SERVICE.clear();
        RegisterRequest harryRequest = new RegisterRequest("hpotter", "jameslilyharry", "harry.potter@hogwarts.edu");
        RegisterResult harryResult = REGISTER_SERVICE.register(harryRequest);
        return harryResult.authToken();
    }

    int getID(String authToken) throws UnauthorizedException, BadRequestException, DataAccessException {
        CreateGameRequest gameRequest = new CreateGameRequest(authToken, "Wizard's Chess");
        return CREATE_GAME_SERVICE.createGame(gameRequest).gameID();
    }

    @Test
    void testJoinGameSuccess() throws DataAccessException, AlreadyTakenException, BadRequestException, UnauthorizedException {
        String authToken = getHarryAuth();
        int gameID = getID(authToken);

        assertDoesNotThrow(() -> JOIN_GAME_SERVICE.joinGame(new JoinGameRequest(authToken, ChessGame.TeamColor.WHITE, gameID)));
        GameData actual = gameDAO.getGame(gameID);
        GameData expected = new GameData(gameID, "hpotter", null, "Wizard's Chess", actual.game());

        assertEquals(expected, actual);

    }

    @Test
    void testJoinGameFailure() throws DataAccessException, AlreadyTakenException, BadRequestException, UnauthorizedException {
        String authToken = getHarryAuth();
        int gameID = getID(authToken);

        JOIN_GAME_SERVICE.joinGame(new JoinGameRequest(authToken, ChessGame.TeamColor.WHITE, gameID));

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
