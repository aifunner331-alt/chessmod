
package com.example.chessmod.engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Game {

    public enum Status {
        ONGOING,
        CHECKMATE,
        STALEMATE,
        DRAW_FIFTY_MOVES,
        DRAW_REPETITION,
        DRAW_INSUFFICIENT_MATERIAL,
        DRAW_AGREED,
        RESIGNATION
    }

    public record MoveResult(boolean accepted, String message) {
    }

    private Position position;
    private final List<String> moveLog = new ArrayList<>();
    private final Map<String, Integer> repetitions = new HashMap<>();

    private Status status = Status.ONGOING;
    private Color winner;

    public Game() {
        this(Position.start());
    }

    public Game(Position startPosition) {
        this.position = startPosition;
        repetitions.put(position.repetitionKey(), 1);
    }

    public Position position() {
        return position;
    }

    public Status status() {
        return status;
    }

    public Color winner() {
        return winner;
    }

    public boolean finished() {
        return status != Status.ONGOING;
    }

    public List<String> moveLog() {
        return List.copyOf(moveLog);
    }

    public Color sideToMove() {
        return position.sideToMove();
    }

    public boolean inCheck() {
        return position.isInCheck(position.sideToMove());
    }

    public MoveResult play(String notation) {
        if (finished()) {
            return new MoveResult(
                    false,
                    "La partita e' gia' terminata."
            );
        }

        String normalized = notation == null
                ? ""
                : notation.trim()
                        .toLowerCase()
                        .replace("-", "");

        if (normalized.length() < 4 || normalized.length() > 5) {
            return new MoveResult(
                    false,
                    "Formato non valido. Usa e2e4 oppure e7e8q."
            );
        }

        int from = Squares.parse(normalized.substring(0, 2));
        int to = Squares.parse(normalized.substring(2, 4));

        if (from < 0 || to < 0) {
            return new MoveResult(
                    false,
                    "Una delle caselle indicate non e' valida."
            );
        }

        PieceType promotion = null;

        if (normalized.length() == 5) {
            promotion = PieceType.fromLetter(normalized.charAt(4));

            if (promotion == null
                    || promotion == PieceType.KING
                    || promotion == PieceType.PAWN) {
                return new MoveResult(
                        false,
                        "Promozione non valida. Usa q, r, b oppure n."
                );
            }
        }

        Piece movingPiece = position.pieceAt(from);

        if (movingPiece == null) {
            return new MoveResult(
                    false,
                    "Non c'e' nessun pezzo su "
                            + Squares.name(from)
                            + "."
            );
        }

        if (movingPiece.color() != position.sideToMove()) {
            return new MoveResult(
                    false,
                    "Quel pezzo non appartiene al giocatore di turno."
            );
        }

        List<Move> matchingMoves = new ArrayList<>();

        for (Move move : position.legalMoves()) {
            if (move.from() == from && move.to() == to) {
                matchingMoves.add(move);
            }
        }

        if (matchingMoves.isEmpty()) {
            return new MoveResult(
                    false,
                    "Mossa illegale: "
                            + Squares.name(from)
                            + Squares.name(to)
                            + "."
            );
        }

        boolean promotionRequired =
                matchingMoves.get(0).promotion() != null;

        Move chosenMove = null;

        if (promotionRequired) {
            if (promotion == null) {
                return new MoveResult(
                        false,
                        "Devi indicare la promozione. "
                                + "Esempio: "
                                + normalized
                                + "q."
                );
            }

            for (Move move : matchingMoves) {
                if (move.promotion() == promotion) {
                    chosenMove = move;
                    break;
                }
            }

            if (chosenMove == null) {
                return new MoveResult(
                        false,
                        "Promozione non valida. Usa q, r, b oppure n."
                );
            }
        } else {
            if (promotion != null) {
                return new MoveResult(
                        false,
                        "Questa mossa non e' una promozione."
                );
            }

            chosenMove = matchingMoves.get(0);
        }

        position = position.makeMove(chosenMove);
        moveLog.add(chosenMove.uci());

        String repetitionKey = position.repetitionKey();

        int repetitionCount = repetitions.merge(
                repetitionKey,
                1,
                Integer::sum
        );

        updateStatus(repetitionCount);

        return new MoveResult(
                true,
                describeLastMove(chosenMove)
        );
    }

    private void updateStatus(int repetitionCount) {
        List<Move> replies = position.legalMoves();

        if (replies.isEmpty()) {
            if (position.isInCheck(position.sideToMove())) {
                status = Status.CHECKMATE;
                winner = position.sideToMove().flip();
            } else {
                status = Status.STALEMATE;
                winner = null;
            }

            return;
        }

        if (position.hasInsufficientMaterial()) {
            status = Status.DRAW_INSUFFICIENT_MATERIAL;
            winner = null;
            return;
        }

        if (repetitionCount >= 3) {
            status = Status.DRAW_REPETITION;
            winner = null;
            return;
        }

        if (position.halfmoveClock() >= 100) {
            status = Status.DRAW_FIFTY_MOVES;
            winner = null;
        }
    }

    private String describeLastMove(Move move) {
        StringBuilder description =
                new StringBuilder(move.uci());

        if (status == Status.CHECKMATE) {
            description.append(" - scacco matto");
        } else if (status == Status.STALEMATE) {
            description.append(" - stallo");
        } else if (inCheck()) {
            description.append(" - scacco");
        }

        return description.toString();
    }

    public void resign(Color playerColor) {
        if (finished()) {
            return;
        }

        status = Status.RESIGNATION;
        winner = playerColor.flip();
    }

    public void agreeDraw() {
        if (finished()) {
            return;
        }

        status = Status.DRAW_AGREED;
        winner = null;
    }

    public String resultText() {
        return switch (status) {
            case ONGOING ->
                    "partita in corso";

            case CHECKMATE ->
                    "scacco matto, vince il "
                            + winner.italian();

            case STALEMATE ->
                    "stallo, patta";

            case DRAW_FIFTY_MOVES ->
                    "patta per la regola delle 50 mosse";

            case DRAW_REPETITION ->
                    "patta per ripetizione tripla";

            case DRAW_INSUFFICIENT_MATERIAL ->
                    "patta per materiale insufficiente";

            case DRAW_AGREED ->
                    "patta per accordo";

            case RESIGNATION ->
                    "abbandono, vince il "
                            + winner.italian();
        };
    }
}
