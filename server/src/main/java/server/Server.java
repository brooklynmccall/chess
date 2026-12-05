package server;

import chess.ChessGame;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import dataaccess.*;
import dataaccess.sql.SQLAuthDAO;
import dataaccess.sql.SQLGameDAO;
import dataaccess.sql.SQLUserDAO;
import io.javalin.*;
import io.javalin.http.Context;
import request.CreateGameRequest;
import request.JoinGameRequest;
import request.LoginRequest;
import request.RegisterRequest;
import result.CreateGameResult;
import result.ListGamesResult;
import result.LoginResult;
import result.RegisterResult;
import server.websocket.ConnectionManager;
import server.websocket.WebsocketHandler;
import service.*;

import java.util.Map;

public class Server {

    private final Javalin javalin = Javalin.create(config -> config.staticFiles.add("web"));
    private final WebsocketHandler websocketHandler;

    private final UserDAO userDAO;
    private final AuthDAO authDAO;
    private final GameDAO gameDAO;

    private final ClearService clearService;
    private final RegisterService registerService;
    private final LoginService loginService;
    private final LogoutService logoutService;
    private final ListGamesService listGamesService;
    private final CreateGameService createGameService;
    private final JoinGameService joinGameService;

    public Server() {
        this.userDAO = new SQLUserDAO();
        this.authDAO = new SQLAuthDAO();
        this.gameDAO = new SQLGameDAO();

        this.websocketHandler = new WebsocketHandler(new ConnectionManager(), authDAO, gameDAO);

        clearService = new ClearService(userDAO, authDAO, gameDAO);
        registerService = new RegisterService(userDAO, authDAO);
        loginService = new LoginService(userDAO, authDAO);
        logoutService = new LogoutService(authDAO);
        listGamesService = new ListGamesService(authDAO, gameDAO);
        createGameService = new CreateGameService(authDAO, gameDAO);
        joinGameService = new JoinGameService(authDAO, gameDAO);

        // Register your endpoints and exception handlers here.
        javalin.delete("/db", this::clear);
        javalin.post("/user", this::register);
        javalin.post("/session", this::login);
        javalin.delete("/session", this::logout);
        javalin.get("/game", this::listGames);
        javalin.post("/game", this::createGame);
        javalin.put("/game", this::joinGame);
        javalin.ws("/ws", ws -> {
            ws.onConnect(websocketHandler);
            ws.onMessage(websocketHandler);
            ws.onClose(websocketHandler);
        });

        javalin.exception(DataAccessException.class, this::dataAccessExceptionHandler);
        javalin.exception(UnauthorizedException.class, this::unauthorizedExceptionHandler);
        javalin.exception(AlreadyTakenException.class, this::alreadyTakenExceptionHandler);
        javalin.exception(BadRequestException.class, this::badRequestExceptionHandler);
        javalin.exception(JsonSyntaxException.class, this::jsonSyntaxExceptionHandler);

    }

    public int run(int desiredPort) {
        try {
            DatabaseManager.createDatabase();
            javalin.start(desiredPort);
            return javalin.port();
        } catch (DataAccessException e) {
            System.err.println("Failed to initialize database: " + e.getMessage());
            return -1;
        }
    }

    public void stop() {
        javalin.stop();
    }

    private void dataAccessExceptionHandler(DataAccessException ex, Context ctx) {
        ctx.status(500);
        ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
    }

    private void unauthorizedExceptionHandler(UnauthorizedException ex, Context ctx) {
        ctx.status(401);
        ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
    }

    private void alreadyTakenExceptionHandler(AlreadyTakenException ex, Context ctx) {
        ctx.status(403);
        ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
    }

    private void badRequestExceptionHandler(BadRequestException ex, Context ctx) {
        ctx.status(400);
        ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
    }

    private void jsonSyntaxExceptionHandler(JsonSyntaxException ex, Context ctx) {
        ctx.status(401);
        ctx.result(new Gson().toJson(Map.of("message", "Error: unauthorized")));
    }

    private void clear(Context ctx) throws DataAccessException {
        clearService.clear();
        ctx.status(200);
        ctx.result(new Gson().toJson(Map.of()));
    }

    private void register(Context ctx) throws AlreadyTakenException, BadRequestException, DataAccessException {
        RegisterRequest request = new Gson().fromJson(ctx.body(), RegisterRequest.class);
        RegisterResult result = registerService.register(request);

        ctx.status(200);
        ctx.result(new Gson().toJson(result));
    }

    private void login(Context ctx) throws DataAccessException, BadRequestException, UnauthorizedException {
        LoginRequest request = new Gson().fromJson(ctx.body(), LoginRequest.class);
        LoginResult result = loginService.login(request);

        ctx.status(200);
        ctx.result(new Gson().toJson(result));
    }

    private void logout(Context ctx) throws DataAccessException, UnauthorizedException {
        String authToken = new Gson().fromJson(ctx.header("Authorization"), String.class);
        logoutService.logout(authToken);

        ctx.status(200);
        ctx.result(new Gson().toJson(Map.of()));
    }

    private void listGames(Context ctx) throws DataAccessException, UnauthorizedException {
        String authToken = new Gson().fromJson(ctx.header("Authorization"), String.class);
        ListGamesResult games = listGamesService.listGames(authToken);

        ctx.status(200);
        ctx.result(new Gson().toJson(games));
    }

    private void createGame(Context ctx) throws DataAccessException, BadRequestException, UnauthorizedException {
        String authToken = new Gson().fromJson(ctx.header("Authorization"), String.class);
        Map<String, String> bodyMap = new Gson().fromJson(ctx.body(), Map.class);
        String gameName = bodyMap.get("gameName");
        CreateGameRequest request = new CreateGameRequest(authToken, gameName);
        CreateGameResult result = createGameService.createGame(request);

        ctx.status(200);
        ctx.result(new Gson().toJson(result));
    }

    private void joinGame(Context ctx) throws DataAccessException, AlreadyTakenException, BadRequestException, UnauthorizedException {
        String authToken = new Gson().fromJson(ctx.header("Authorization"), String.class);
        Map<String, Object> bodyMap = new Gson().fromJson(ctx.body(), Map.class);
        if (bodyMap.get("playerColor") == null
                || ((!bodyMap.get("playerColor").equals("BLACK")) && (!bodyMap.get("playerColor").equals("WHITE")))
                || bodyMap.get("gameID") == null) {
            throw new BadRequestException("Error: bad request");
        }
        ChessGame.TeamColor color = ChessGame.TeamColor.valueOf((String) bodyMap.get("playerColor"));
        int gameID = ((Double) bodyMap.get("gameID")).intValue();
        JoinGameRequest request = new JoinGameRequest(authToken, color, gameID);
        joinGameService.joinGame(request);
        ctx.status(200);
        ctx.result(new Gson().toJson(Map.of()));
    }

}
