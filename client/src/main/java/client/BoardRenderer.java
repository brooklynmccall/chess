package client;

import chess.*;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import static ui.EscapeSequences.*;

public class BoardRenderer {
    private final ChessBoard board;
    private final ChessGame.TeamColor color;

    public BoardRenderer(ChessBoard board, ChessGame.TeamColor color) {
        this.board = board;
        this.color = color;

    }

    public String drawBoard() {
        StringBuilder boardString = new StringBuilder();
        boardString.append(getHeaderString());

        if (color == ChessGame.TeamColor.BLACK) {
            for (int row = 1; row <= 8; row++) {
                ChessPiece[] pieceRow = board.getRow(row);
                boardString.append(getRowString(row, pieceRow));
            }
        } else {
            for (int row = 8; row >= 1; row--) {
                ChessPiece[] pieceRow = board.getRow(row);
                boardString.append(getRowString(row, pieceRow));
            }
        }

        boardString.append(getHeaderString());
        return boardString.toString();
    }

    public String drawHighlightedBoard(Collection<ChessMove> moves) {
        StringBuilder boardString = new StringBuilder();
        boardString.append(getHeaderString());

        if (color == ChessGame.TeamColor.BLACK) {
            for (int row = 1; row <= 8; row++) {
                ChessPiece[] pieceRow = board.getRow(row);
                boardString.append(getHighlightedRowString(row, pieceRow, moves));
            }
        } else {
            for (int row = 8; row >= 1; row--) {
                ChessPiece[] pieceRow = board.getRow(row);
                boardString.append(getHighlightedRowString(row, pieceRow, moves));
            }
        }

        boardString.append(getHeaderString());
        return boardString.toString();
    }

    private String getHeaderString() {
        if (color == ChessGame.TeamColor.BLACK) {
            return SET_BG_COLOR_LIGHT_GREY + "    h  g  f  e  d  c  b  a    " + RESET_BG_COLOR + "\n";
        } else {
            return SET_BG_COLOR_LIGHT_GREY + "    a  b  c  d  e  f  g  h    " + RESET_BG_COLOR + "\n";
        }
    }

    private String getRowString(int row, ChessPiece[] pieces) {
        StringBuilder rowString = new StringBuilder();
        rowString.append(SET_BG_COLOR_LIGHT_GREY + " ").append(row).append(" ");

        if (color == ChessGame.TeamColor.BLACK) {
            for (int col = 7; col >= 0; col--) {
                rowString.append(getColor(row, col));
                rowString.append(getPieceString(pieces[col]));
            }
        } else {
            for (int col = 0; col < 8; col++) {
                rowString.append(getColor(row, col));
                rowString.append(getPieceString(pieces[col]));
            }
        }

        rowString.append(SET_BG_COLOR_LIGHT_GREY + RESET_TEXT_COLOR + " ").append(row).append(" ").append(RESET_BG_COLOR).append("\n");
        return rowString.toString();
    }

    private String getHighlightedRowString(int row, ChessPiece[] pieces, Collection<ChessMove> moves) {
        StringBuilder rowString = new StringBuilder();
        rowString.append(SET_BG_COLOR_LIGHT_GREY + " ").append(row).append(" ");

        if (color == ChessGame.TeamColor.BLACK) {
            for (int col = 7; col >= 0; col--) {
                rowString.append(getHighlightedColor(row, col, moves));
                rowString.append(getPieceString(pieces[col]));
            }
        } else {
            for (int col = 0; col < 8; col++) {
                rowString.append(getHighlightedColor(row, col, moves));
                rowString.append(getPieceString(pieces[col]));
            }
        }

        rowString.append(SET_BG_COLOR_LIGHT_GREY + RESET_TEXT_COLOR + " ").append(row).append(" ").append(RESET_BG_COLOR).append("\n");
        return rowString.toString();
    }

    private String getColor(int row, int column) {
        if (row % 2 == 0) {
            if (column % 2 == 0) {
                return SET_BG_COLOR_WHITE;
            } else {
                return SET_BG_COLOR_BLACK;
            }
        } else {
            if (column %2 == 0) {
                return SET_BG_COLOR_BLACK;
            } else {
                return SET_BG_COLOR_WHITE;
            }
        }
    }

    private String getHighlightedColor(int row, int column, Collection<ChessMove> moves) {
        Set<ChessPosition> endPos = getEndPos(moves);
        ChessPosition pos = new ChessPosition(row, column);

        if (endPos.contains(pos)) {
            if (row % 2 == 0) {
                if (column % 2 == 0) {
                    return SET_BG_COLOR_GREEN;
                } else {
                    return SET_BG_COLOR_DARK_GREEN;
                }
            } else {
                if (column %2 == 0) {
                    return SET_BG_COLOR_DARK_GREEN;
                } else {
                    return SET_BG_COLOR_GREEN;
                }
            }
        } else {
            return getColor(row, column);
        }
    }

    private String getPieceString(ChessPiece piece) {
        StringBuilder pieceString = new StringBuilder();
        if (piece == null) {
            return "   ";
        }

        if (piece.getTeamColor() == ChessGame.TeamColor.BLACK) {
            pieceString.append(SET_TEXT_COLOR_BLUE);
        } else {
            pieceString.append(SET_TEXT_COLOR_RED);
        }

        ChessPiece.PieceType type = piece.getPieceType();
        if (type == ChessPiece.PieceType.ROOK) {
            pieceString.append(" R ");
        } else if (type == ChessPiece.PieceType.KNIGHT) {
            pieceString.append(" N ");
        } else if (type == ChessPiece.PieceType.BISHOP) {
            pieceString.append(" B ");
        } else if (type == ChessPiece.PieceType.QUEEN) {
            pieceString.append(" Q ");
        } else if (type == ChessPiece.PieceType.KING) {
            pieceString.append(" K ");
        } else if (type == ChessPiece.PieceType.PAWN) {
            pieceString.append(" P ");
        }

        return pieceString.toString();
    }

    private Set<ChessPosition> getEndPos(Collection<ChessMove> moves) {
        Set<ChessPosition> endPos = new HashSet<>();
        for (ChessMove move : moves) {
            int row = move.getEndPosition().getRow();
            int column = move.getEndPosition().getColumn() - 1;
            ChessPosition newPos = new ChessPosition(row, column);
            endPos.add(newPos);
        }
        return endPos;
    }
}
