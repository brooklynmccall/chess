package client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Scanner;

import chess.ChessBoard;
import chess.ChessGame;
import com.google.gson.Gson;
import exception.ResponseException;
import model.GameData;
import request.*;
import result.*;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

public class ChessClient implements ServerMessageObserver { // implements NotificationHandler {
    private State state;
    private final Scanner scanner;
    private final ServerFacade server;
    private String authToken;
    private ArrayList<GameData> games;
    private int gameNum;
    private ChessGame.TeamColor color;

    public ChessClient(String serverUrl) throws ResponseException {
        server = new ServerFacade(serverUrl);
        state = State.SIGNEDOUT;
        scanner = new Scanner(System.in);
        authToken = null;
        games = new ArrayList<>();
    }

    public void run() {
        System.out.println("Welcome to Chess. Type help to get started.\n");

        while(!state.equals(State.QUIT)) {
            String input = scanner.nextLine();

            try {
                if (state == State.SIGNEDOUT) {
                    handlePreLogin(input);
                } else if (state == State.SIGNEDIN) {
                    handlePostLogin(input);
                } else if (state == State.PLAYING) {
                    handleGameplay(input);
                }
            } catch (ResponseException ex) {
                System.out.println(ex.getMessage());
                System.out.println("Please try again.\n");
            }
        }
        System.out.println();
    }

    private void handlePreLogin(String input) throws ResponseException {
        String[] tokens = input.split(" ");
        String cmd = (tokens.length > 0) ? tokens[0].toLowerCase() : "help";
        String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);

        if (cmd.equals("register")) {
            System.out.println(register(params));
        } else if (cmd.equals("login")) {
            System.out.println(login(params));
        } else if (cmd.equals("quit")) {
            System.out.println("Exited program");
            state = State.QUIT;
        } else {
            System.out.println(preHelp());
        }
    }

    private String register(String[] params) throws ResponseException{
        if (params.length == 3) {
            RegisterRequest registerRequest = new RegisterRequest(params[0], params[1], params[2]);
            RegisterResult registerResult = server.register(registerRequest);
            state = State.SIGNEDIN;
            authToken = registerResult.authToken();
            return String.format("Logged in as %s. Type help for options.%n", registerResult.username());
        } else {
            return "Provided wrong number of inputs. Please try again.\n";
        }
    }

    private String login(String[] params) throws ResponseException{
        if (params.length == 2) {
            LoginRequest loginRequest = new LoginRequest(params[0], params[1]);
            LoginResult loginResult = server.login(loginRequest);
            state = State.SIGNEDIN;
            authToken = loginResult.authToken();
            return String.format("Logged in as %s. Type help for options.%n", loginResult.username());
        } else {
            return "Provided wrong number of inputs. Please try again.\n";
        }
    }

    private String preHelp() {
        return """
                register <USERNAME> <PASSWORD> <EMAIL> - to create an account
                login <USERNAME> <PASSWORD> - to play chess
                quit - playing chess
                help - with possible commands
                """;
    }

    private void handlePostLogin(String input) throws ResponseException {
        String[] tokens = input.split(" ");
        String cmd = (tokens.length > 0) ? tokens[0].toLowerCase() : "help";
        String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);

        if (cmd.equals("create")) {
            System.out.println(create(params));
        } else if (cmd.equals("list")) {
            System.out.println(list());
        } else if (cmd.equals("join")) {
            System.out.println(join(params));
        } else if (cmd.equals("observe")) {
            System.out.println(observe(params));
        } else if (cmd.equals("logout")) {
            System.out.println(logout());
        } else if (cmd.equals("quit")) {
            System.out.println("Exited program");
            state = State.QUIT;
        } else {
            System.out.println(postHelp());
        }
    }

    private String create(String[] params) throws ResponseException {
        if (params.length == 1) {
            CreateGameRequest createGameRequest = new CreateGameRequest(authToken, params[0]);
            server.createGame(createGameRequest);
            state = State.SIGNEDIN;
            return String.format("Created game %s.%n", params[0]);
        } else {
            return "Provided wrong number of inputs. Please try again.\n";
        }
    }

    private String join(String[] params) throws ResponseException {
        if (params.length == 2) {
            int gameID;
            games = new ArrayList<>(Arrays.asList(server.listGames(authToken).games()));

            try {
                gameNum = Integer.parseInt(params[0]) - 1;
            } catch (NumberFormatException e) {
                return "First argument was not a number. Please try again.\n";
            }

            if (gameNum >= 0 && gameNum < games.size()) {
                gameID = games.get(gameNum).gameID();
            } else {
                return "First argument didn't match a game. Please try again.\n";
            }

            if (params[1].equalsIgnoreCase("white")) {
                color = ChessGame.TeamColor.WHITE;
            } else if (params[1].equalsIgnoreCase("black")) {
                color = ChessGame.TeamColor.BLACK;
            } else {
                return "Second argument was not white or black. Please try again.\n";
            }

            JoinGameRequest joinGameRequest = new JoinGameRequest(authToken, color, gameID);
            server.setObserver(this);
            server.joinGame(joinGameRequest);
            state = State.PLAYING;
            return String.format("Joined game %s.%n", games.get(gameNum).gameName());
        } else {
            return "Provided wrong number of inputs. Please try again.\n";
        }
    }

    private String list() throws ResponseException {
        games = new ArrayList<>(Arrays.asList(server.listGames(authToken).games()));
        StringBuilder gamesList = new StringBuilder();
        for(int i = 1; i <= games.size(); i++) {
            GameData game = games.get(i-1);
            gamesList.append(String.format("%d. %s%n   White: %s%n   Black: %s%n", i, game.gameName(), game.whiteUsername(), game.blackUsername()));
        }
        return gamesList.toString();
    }

    private String observe(String[] params) throws ResponseException {
        if (params.length == 1) {
            games = new ArrayList<>(Arrays.asList(server.listGames(authToken).games()));

            try {
                gameNum = Integer.parseInt(params[0]) - 1;
            } catch (NumberFormatException e) {
                return "First argument was not a number. Please try again.\n";
            }

            if (gameNum >= 0 && gameNum < games.size()) {
                GameData game = games.get(gameNum);
                server.setObserver(this);
                server.observeGame(new ObserveGameRequest(authToken, game.gameID()));
                state = State.PLAYING;
                return String.format("Observing game %s.%n", games.get(gameNum).gameName());
            } else {
                return "First argument didn't match a game. Please try again.\n";
            }

        } else {
            return "Provided wrong number of inputs. Please try again.\n";
        }
    }

    private String logout() throws ResponseException {
        server.logout(authToken);
        authToken = null;
        state = State.SIGNEDOUT;
        return "Logged out. Type help for options.\n";
    }

    private String postHelp() {
        return """
                create <NAME> - a game
                list - games
                join <ID> [WHITE|BLACK] - a game
                observe <ID> - a game
                logout - when you are done
                quit - playing chess
                help - with possible commands
                """;
    }

    private void handleGameplay(String input) throws ResponseException {
        String[] tokens = input.toLowerCase().split(" ");
        String cmd = (tokens.length > 0) ? tokens[0] : "help";
        // String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);


        if (cmd.equals("leave")) {
            System.out.println(leave());
        } else if (cmd.equals("quit")) {
            System.out.println("Exited program");
            state = State.QUIT;
        } else if (cmd.equals("render")){
            System.out.println(render());
        } else {
            System.out.println(playHelp());
        }
    }

    private String leave() {
        GameData game = games.get(gameNum);
        if (color == ChessGame.TeamColor.WHITE) {
            games.set(gameNum, new GameData(game.gameID(), null, game.blackUsername(), game.gameName(), game.game()));
        } else if (color == ChessGame.TeamColor.BLACK) {
            games.set(gameNum, new GameData(game.gameID(), game.whiteUsername(), null, game.gameName(), game.game()));
        }

        color = null;
        gameNum = -1;
        state = State.SIGNEDIN;
        return "Left game.\n";
    }

    private String render() {
        GameData game = games.get(gameNum);
        ChessBoard board = game.game().getBoard();
        BoardRenderer renderer = new BoardRenderer(board, color);
        return(renderer.drawBoard());
    }

    private String playHelp() {
        return """
                leave - game
                render - game board
                quit - playing chess
                help - with possible commands
                """;
    }

    @Override
    public void notify(ServerMessage message) {
        if (message instanceof LoadGameMessage load) {
            ChessGame game = load.getGame();
            GameData oldGame = games.get(gameNum);
            games.set(gameNum, new GameData(oldGame.gameID(), oldGame.whiteUsername(), oldGame.blackUsername(), oldGame.gameName(), game));
            System.out.println(render());
        } else if (message instanceof NotificationMessage notify) {
            System.out.println(notify.getMessage());
        } else if (message instanceof ErrorMessage error) {
            System.out.println(error.getMessage());
        }
    }
}
