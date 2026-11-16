package client;

import chess.ChessGame;
import exception.ResponseException;
import model.GameData;
import org.junit.jupiter.api.*;
import server.Server;
import server.ServerFacade;
import service.request.*;
import service.result.*;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ServerFacadeTests {

    private static Server server;
    static ServerFacade facade;

    @BeforeAll
    public static void init() {
        server = new Server();
        var port = server.run(0);
        System.out.println("Started test HTTP server on " + port);
        facade = new ServerFacade(port);
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    @BeforeEach
    public void clear() throws Exception {
        facade.clear();
    }


    @Test
    public void testClear() throws Exception {
        assertDoesNotThrow(facade::clear);
    }

    @Test
    public void testRegisterSuccess() throws Exception {
        RegisterRequest request = (new RegisterRequest("player1", "password", "p1@email.com"));
        var authData = facade.register(request);
        assertTrue(authData.authToken().length() > 10);
    }

    @Test
    public void testRegisterFailure() throws Exception {
        RegisterRequest request = (new RegisterRequest("player1", "password", "p1@email.com"));
        facade.register(request);
        ResponseException error = assertThrows(ResponseException.class, () -> facade.register(request));
        assert(error.code() == ResponseException.Code.AlreadyTakenError);
    }

    @Test
    public void testLogoutSuccess() throws Exception {
        RegisterRequest request = (new RegisterRequest("player1", "password", "p1@email.com"));
        var authData = facade.register(request);
        assertDoesNotThrow(() -> facade.logout(authData.authToken()));
    }

    @Test
    public void testLogoutFailure() throws Exception {
        RegisterRequest request = (new RegisterRequest("player1", "password", "p1@email.com"));
        facade.register(request);
        ResponseException error = assertThrows(ResponseException.class, () -> facade.logout("Alohamora"));
        assert(error.code() == ResponseException.Code.AuthorizationError);
    }

    @Test
    public void testLoginSuccess() throws Exception {
        RegisterRequest registerRequest = (new RegisterRequest("player1", "password", "p1@email.com"));
        var authData = facade.register(registerRequest);
        facade.logout(authData.authToken());

        LoginRequest loginRequest = (new LoginRequest("player1", "password"));
        var newAuthData = facade.login(loginRequest);
        assertTrue(newAuthData.authToken().length() > 10);
    }

    @Test
    public void testLoginFailure() throws Exception {
        RegisterRequest registerRequest = (new RegisterRequest("player1", "password", "p1@email.com"));
        var authData = facade.register(registerRequest);
        facade.logout(authData.authToken());

        LoginRequest loginRequest = (new LoginRequest("player1", "wrongPassword"));
        ResponseException error = assertThrows(ResponseException.class, () -> facade.login(loginRequest));
        assert(error.code() == ResponseException.Code.AuthorizationError);
    }

    @Test
    @Order(1)
    public void testCreateGameSuccess() throws Exception {
        RegisterRequest registerRequest = (new RegisterRequest("player1", "password", "p1@email.com"));
        var authData = facade.register(registerRequest);
        CreateGameRequest createGameRequest = new CreateGameRequest(authData.authToken(), "game1");
        CreateGameResult createGameResult = facade.createGame(createGameRequest);
        assertEquals(1, createGameResult.gameID());
    }

    @Test
    public void testCreateGameFailure() throws Exception {
        RegisterRequest registerRequest = (new RegisterRequest("player1", "password", "p1@email.com"));
        var authData = facade.register(registerRequest);
        CreateGameRequest createGameRequest = new CreateGameRequest(authData.authToken(), "");
        ResponseException error = assertThrows(ResponseException.class, () -> facade.createGame(createGameRequest));
        assert(error.code() == ResponseException.Code.ClientError);
    }

    @Test
    public void testListGamesSuccess() throws Exception {
        RegisterRequest registerRequest = (new RegisterRequest("player1", "password", "p1@email.com"));
        var authData = facade.register(registerRequest);
        CreateGameRequest request1 = new CreateGameRequest(authData.authToken(), "game1");
        facade.createGame(request1);
        CreateGameRequest request2 = new CreateGameRequest(authData.authToken(), "game2");
        facade.createGame(request2);
        CreateGameRequest request3 = new CreateGameRequest(authData.authToken(), "game3");
        facade.createGame(request3);
        ListGamesResult gamesResult = facade.listGames(authData.authToken());
        assertEquals(3, gamesResult.games().length);
    }

    @Test
    public void testListGamesFailure() throws Exception {
        RegisterRequest registerRequest = (new RegisterRequest("player1", "password", "p1@email.com"));
        var authData = facade.register(registerRequest);
        CreateGameRequest createGameRequest = new CreateGameRequest(authData.authToken(), "");
        ResponseException error = assertThrows(ResponseException.class, () -> facade.createGame(createGameRequest));
        assert(error.code() == ResponseException.Code.ClientError);
    }

    @Test
    @Order(2)
    public void testJoinGameSuccess() throws Exception {
        RegisterRequest registerRequest = (new RegisterRequest("player1", "password", "p1@email.com"));
        var authData = facade.register(registerRequest);

        CreateGameRequest createGameRequest = new CreateGameRequest(authData.authToken(), "game1");
        int gameID = facade.createGame(createGameRequest).gameID();

        JoinGameRequest joinGameRequest = new JoinGameRequest(authData.authToken(), ChessGame.TeamColor.BLACK, gameID);
        assertDoesNotThrow(() -> facade.joinGame(joinGameRequest));

        ListGamesResult result = facade.listGames(authData.authToken());
        GameData[] games = {new GameData(gameID, null, "player1", "game1", new ChessGame())};
        ListGamesResult expected = new ListGamesResult(games);
        assert(expected.equals(result));
    }

}
