package client;

import chess.ChessMove;
import com.google.gson.Gson;
import exception.ResponseException;
import result.*;
import request.*;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;

import java.net.*;
import java.net.http.*;
import java.net.http.HttpClient;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.Map;

public class ServerFacade {
    private final HttpClient client = HttpClient.newHttpClient();
    private final String serverUrl;
    private ServerMessageObserver observer;
    private WebsocketCommunicator ws;

    public ServerFacade(String url) {
        serverUrl = url;
        this.observer = null;
        ws = null;
    }

    public void setObserver(ServerMessageObserver observer) {
        this.observer = observer;
    }

    public void clear() throws ResponseException {
        var request = buildRequest("DELETE", "/db", null);
        var response = sendRequest(request);
        handleResponse(response, null);
    }

    public RegisterResult register(RegisterRequest registerRequest) throws ResponseException {
        var request = buildRequest("POST", "/user", registerRequest);
        var response = sendRequest(request);
        return handleResponse(response, RegisterResult.class);
    }

    public LoginResult login(LoginRequest loginRequest) throws ResponseException {
        var request = buildRequest("POST", "/session", loginRequest);
        var response = sendRequest(request);
        return handleResponse(response, LoginResult.class);
    }

    public void logout(String authToken) throws ResponseException {
        Map<String, String> authHeader = Map.of("Authorization", authToken);
        var request = buildRequest("DELETE", "/session", null, authHeader);
        var response = sendRequest(request);
        handleResponse(response, null);
    }

    public ListGamesResult listGames(String authToken) throws ResponseException {
        Map<String, String> authHeader = Map.of("Authorization", authToken);
        var request = buildRequest("GET", "/game", null, authHeader);
        var response = sendRequest(request);
        return handleResponse(response, ListGamesResult.class);
    }

    public CreateGameResult createGame(CreateGameRequest createGameRequest) throws ResponseException {
        Map<String, String> authHeader = Map.of("Authorization", createGameRequest.authToken());
        Map<String, String> body = Map.of("gameName", createGameRequest.gameName());
        var request = buildRequest("POST", "/game", body, authHeader);
        var response = sendRequest(request);
        return handleResponse(response, CreateGameResult.class);
    }

    public void joinGame(JoinGameRequest joinGameRequest) throws ResponseException {
        Map<String, String> authHeader = Map.of("Authorization", joinGameRequest.authToken());
        Map<String, ?> body = Map.of("playerColor", joinGameRequest.color(), "gameID", joinGameRequest.gameID());
        var request = buildRequest("PUT", "/game", body, authHeader);
        var response = sendRequest(request);
        handleResponse(response, null);
        connect(joinGameRequest.authToken(), joinGameRequest.gameID());
    }

    public void observeGame(ObserveGameRequest observeGameRequest) throws ResponseException {
        connect(observeGameRequest.authToken(), observeGameRequest.gameID());
    }

    public void leaveGame(String authToken, int gameID) throws ResponseException{
        if (this.ws == null) {
            this.ws = new WebsocketCommunicator(serverUrl, observer);
        }
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID);
        ws.send(command);
    }

    public void resignGame(String authToken, int gameID) throws ResponseException{
        if (this.ws == null) {
            this.ws = new WebsocketCommunicator(serverUrl, observer);
        }
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID);
        ws.send(command);
    }

    public void makeMove(String authToken, int gameID, ChessMove move) throws ResponseException {
        if (this.ws == null) {
            this.ws = new WebsocketCommunicator(serverUrl, observer);
        }
        MakeMoveCommand command = new MakeMoveCommand(UserGameCommand.CommandType.MAKE_MOVE, authToken, gameID, move);
        ws.send(command);
    }

    private HttpRequest buildRequest(String method, String path, Object body) {
        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + path))
                .method(method, makeRequestBody(body));
        if (body != null) {
            request.setHeader("Content-Type", "application/json");
        }
        return request.build();
    }

    private HttpRequest buildRequest(String method, String path, Object body, Map<String, String> headers) {
        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + path))
                .method(method, makeRequestBody(body));
        if (body != null) {
            request.setHeader("Content-Type", "application/json");
        }
        if (headers != null) {
            headers.forEach(request::setHeader);
        }
        return request.build();
    }

    private BodyPublisher makeRequestBody(Object request) {
        if (request != null) {
            return BodyPublishers.ofString(new Gson().toJson(request));
        } else {
            return BodyPublishers.noBody();
        }
    }

    private HttpResponse<String> sendRequest(HttpRequest request) throws ResponseException {
        try {
            return client.send(request, BodyHandlers.ofString());
        } catch (Exception ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

    private <T> T handleResponse(HttpResponse<String> response, Class<T> responseClass) throws ResponseException {
        int status = response.statusCode();
        if (!isSuccessful(status)) {
            var body = response.body();
            if (body != null) {
                throw ResponseException.fromJson(status, body);
            }

            throw new ResponseException(ResponseException.fromHttpStatusCode(status), "other failure: " + status);
        }

        if (responseClass != null) {
            return new Gson().fromJson(response.body(), responseClass);
        }

        return null;
    }

    private void connect(String authToken, int gameID) throws ResponseException {
        if (this.ws == null) {
            this.ws = new WebsocketCommunicator(serverUrl, observer);
        }
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID);
        ws.send(command);
    }

    private boolean isSuccessful(int status) {
        return status / 100 == 2;
    }

}
