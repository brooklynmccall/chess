package request;

import chess.ChessGame;

public record ObserveGameRequest(
        String authToken,
        int gameID
) {
}