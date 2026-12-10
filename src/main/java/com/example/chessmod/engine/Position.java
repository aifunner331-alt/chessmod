package com.example.chessmod.engine;

import java.util.ArrayList;
import java.util.List;

public final class Position {

    public static final String START_FEN =
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    private static final int[][] KNIGHT_DELTAS = {
            {1, 2},
            {2, 1},
            {2, -1},
            {1, -2},
            {-1, -2},
            {-2, -1},
            {-2, 1},
            {-1, 2}
    };

    private static final int[][] DIAGONALS = {
            {1, 1},
            {1, -1},
            {-1, 1},
            {-1, -1}
    };

    private static final int[][] ORTHOGONALS = {
            {1, 0},
            {-1, 0},
            {0, 1},
            {0, -1}
    };

    private final Piece[] squares;
    private final Color sideToMove;

    private final boolean whiteKingside;
    private final boolean whiteQueenside;
    private final boolean blackKingside;
    private final boolean blackQueenside;

    private final int epSquare;
    private final int halfmoveClock;
    private final int fullmoveNumber;

    private Position(
            Piece[] squares,
            Color sideToMove,
            boolean whiteKingside,
            boolean whiteQueenside,
            boolean blackKingside,
            boolean blackQueenside,
            int epSquare,
            int halfmoveClock,
            int fullmoveNumber
    ) {
        this.squares = squares;
        this.sideToMove = sideToMove;
        this.whiteKingside = whiteKingside;
        this.whiteQueenside = whiteQueenside;
        this.blackKingside = blackKingside;
        this.blackQueenside = blackQueenside;
        this.epSquare = epSquare;
        this.halfmoveClock = halfmoveClock;
        this.fullmoveNumber = fullmoveNumber;
    }

    public static Position start() {
        return fromFen(START_FEN);
    }

    public Piece pieceAt(int square) {
        if (square < 0 || square >= 64) {
            return null;
        }

        return squares[square];
    }

    public Color sideToMove() {
        return sideToMove;
    }

    public int epSquare() {
        return epSquare;
    }

    public int halfmoveClock() {
        return halfmoveClock;
    }

    public int fullmoveNumber() {
        return fullmoveNumber;
    }

    public static Position fromFen(String fen) {
        if (fen == null || fen.isBlank()) {
            throw new IllegalArgumentException("La FEN non puo' essere vuota.");
        }

        String[] parts = fen.trim().split("\\s+");

        if (parts.length < 4) {
            throw new IllegalArgumentException(
                    "FEN incompleta: " + fen
            );
        }

        Piece[] board = new Piece[64];
        String[] rows = parts[0].split("/");

        if (rows.length != 8) {
            throw new IllegalArgumentException(
                    "FEN non valida: devono esserci 8 traverse."
            );
        }

        for (int rank = 7; rank >= 0; rank--) {
            String row = rows[7 - rank];
            int file = 0;

            for (int index = 0; index < row.length(); index++) {
                char value = row.charAt(index);

                if (Character.isDigit(value)) {
                    int emptySquares = value - '0';

                    if (emptySquares < 1 || emptySquares > 8) {
                        throw new IllegalArgumentException(
                                "Numero non valido nella FEN: " + value
                        );
                    }

                    file += emptySquares;
                } else {
                    Piece piece = Piece.fromFen(value);

                    if (piece == null) {
                        throw new IllegalArgumentException(
                                "Pezzo non valido nella FEN: " + value
                        );
                    }

                    if (file >= 8) {
                        throw new IllegalArgumentException(
                                "Traversa troppo lunga nella FEN."
                        );
                    }

                    board[Squares.of(file, rank)] = piece;
                    file++;
                }
            }

            if (file != 8) {
                throw new IllegalArgumentException(
                        "Ogni traversa della FEN deve contenere 8 caselle."
                );
            }
        }

        Color side;

        if (parts[1].equals("w")) {
            side = Color.WHITE;
        } else if (parts[1].equals("b")) {
            side = Color.BLACK;
        } else {
            throw new IllegalArgumentException(
                    "Turno non valido nella FEN: " + parts[1]
            );
        }

        String castling = parts[2];

        boolean whiteKingside = castling.contains("K");
        boolean whiteQueenside = castling.contains("Q");
        boolean blackKingside = castling.contains("k");
        boolean blackQueenside = castling.contains("q");

        int enPassantSquare = -1;

        if (!parts[3].equals("-")) {
            enPassantSquare = Squares.parse(parts[3]);

            if (enPassantSquare < 0) {
                throw new IllegalArgumentException(
                        "Casella en passant non valida: " + parts[3]
                );
            }
        }

        int halfmove = parts.length > 4
                ? parseInteger(parts[4], 0)
                : 0;

        int fullmove = parts.length > 5
                ? parseInteger(parts[5], 1)
                : 1;

        return new Position(
                board,
                side,
                whiteKingside,
                whiteQueenside,
                blackKingside,
                blackQueenside,
                enPassantSquare,
                Math.max(0, halfmove),
                Math.max(1, fullmove)
        );
    }

    private static int parseInteger(
            String text,
            int fallback
    ) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    public String toFen() {
        return boardFen()
                + " "
                + (sideToMove == Color.WHITE ? "w" : "b")
                + " "
                + castlingFen()
                + " "
                + (epSquare < 0 ? "-" : Squares.name(epSquare))
                + " "
                + halfmoveClock
                + " "
                + fullmoveNumber;
    }

    public String repetitionKey() {
        return boardFen()
                + "|"
                + sideToMove
                + "|"
                + castlingFen()
                + "|"
                + enPassantKey();
    }

    private String boardFen() {
        StringBuilder builder = new StringBuilder();

        for (int rank = 7; rank >= 0; rank--) {
            int emptySquares = 0;

            for (int file = 0; file < 8; file++) {
                Piece piece = squares[Squares.of(file, rank)];

                if (piece == null) {
                    emptySquares++;
                } else {
                    if (emptySquares > 0) {
                        builder.append(emptySquares);
                        emptySquares = 0;
                    }

                    builder.append(piece.fenChar());
                }
            }

            if (emptySquares > 0) {
                builder.append(emptySquares);
            }

            if (rank > 0) {
                builder.append('/');
            }
        }

        return builder.toString();
    }

    private String castlingFen() {
        StringBuilder builder = new StringBuilder();

        if (whiteKingside) {
            builder.append('K');
        }

        if (whiteQueenside) {
            builder.append('Q');
        }

        if (blackKingside) {
            builder.append('k');
        }

        if (blackQueenside) {
            builder.append('q');
        }

        if (builder.length() == 0) {
            return "-";
        }

        return builder.toString();
    }

    private String enPassantKey() {
        if (epSquare < 0) {
            return "-";
        }

        int targetFile = Squares.file(epSquare);
        int targetRank = Squares.rank(epSquare);

        int pawnRank = sideToMove == Color.WHITE
                ? targetRank - 1
                : targetRank + 1;

        for (int deltaFile : new int[]{-1, 1}) {
            int pawnFile = targetFile + deltaFile;

            if (!Squares.valid(pawnFile, pawnRank)) {
                continue;
            }

            Piece piece = squares[Squares.of(pawnFile, pawnRank)];

            if (piece != null
                    && piece.color() == sideToMove
                    && piece.type() == PieceType.PAWN) {
                return Squares.name(epSquare);
            }
        }

        return "-";
    }

    public int kingSquare(Color color) {
        for (int square = 0; square < 64; square++) {
            Piece piece = squares[square];

            if (piece != null
                    && piece.type() == PieceType.KING
                    && piece.color() == color) {
                return square;
            }
        }

        return -1;
    }

    public boolean isInCheck(Color color) {
        int kingSquare = kingSquare(color);

        if (kingSquare < 0) {
            return true;
        }

        return isAttacked(kingSquare, color.flip());
    }

    public boolean isAttacked(
            int target,
            Color attackingColor
    ) {
        int targetFile = Squares.file(target);
        int targetRank = Squares.rank(target);

        int pawnRank = attackingColor == Color.WHITE
                ? targetRank - 1
                : targetRank + 1;

        for (int deltaFile : new int[]{-1, 1}) {
            int file = targetFile + deltaFile;

            if (!Squares.valid(file, pawnRank)) {
                continue;
            }

            Piece piece = squares[Squares.of(file, pawnRank)];

            if (piece != null
                    && piece.color() == attackingColor
                    && piece.type() == PieceType.PAWN) {
                return true;
            }
        }

        for (int[] delta : KNIGHT_DELTAS) {
            int file = targetFile + delta[0];
            int rank = targetRank + delta[1];

            if (!Squares.valid(file, rank)) {
                continue;
            }

            Piece piece = squares[Squares.of(file, rank)];

            if (piece != null
                    && piece.color() == attackingColor
                    && piece.type() == PieceType.KNIGHT) {
                return true;
            }
        }

        for (int deltaFile = -1; deltaFile <= 1; deltaFile++) {
            for (int deltaRank = -1; deltaRank <= 1; deltaRank++) {
                if (deltaFile == 0 && deltaRank == 0) {
                    continue;
                }

                int file = targetFile + deltaFile;
                int rank = targetRank + deltaRank;

                if (!Squares.valid(file, rank)) {
                    continue;
                }

                Piece piece = squares[Squares.of(file, rank)];

                if (piece != null
                        && piece.color() == attackingColor
                        && piece.type() == PieceType.KING) {
                    return true;
                }
            }
        }

        if (slidingAttack(
                targetFile,
                targetRank,
                attackingColor,
                DIAGONALS,
                PieceType.BISHOP
        )) {
            return true;
        }

        return slidingAttack(
                targetFile,
                targetRank,
                attackingColor,
                ORTHOGONALS,
                PieceType.ROOK
        );
    }

    private boolean slidingAttack(
            int targetFile,
            int targetRank,
            Color attackingColor,
            int[][] directions,
            PieceType linePiece
    ) {
        for (int[] direction : directions) {
            int file = targetFile;
            int rank = targetRank;

            while (true) {
                file += direction[0];
                rank += direction[1];

                if (!Squares.valid(file, rank)) {
                    break;
                }

                Piece piece = squares[Squares.of(file, rank)];

                if (piece == null) {
                    continue;
                }

                if (piece.color() == attackingColor
                        && (piece.type() == linePiece
                        || piece.type() == PieceType.QUEEN)) {
                    return true;
                }

                break;
            }
        }

        return false;
    }

    public List<Move> legalMoves() {
        List<Move> pseudoLegalMoves = pseudoLegalMoves();
        List<Move> legalMoves = new ArrayList<>();

        for (Move move : pseudoLegalMoves) {
            Position afterMove = makeMove(move);

            if (!afterMove.isInCheck(sideToMove)) {
                legalMoves.add(move);
            }
        }

        return legalMoves;
    }

    private List<Move> pseudoLegalMoves() {
        List<Move> result = new ArrayList<>();

        for (int square = 0; square < 64; square++) {
            Piece piece = squares[square];

            if (piece == null || piece.color() != sideToMove) {
                continue;
            }

            switch (piece.type()) {
                case PAWN ->
                        pawnMoves(square, piece, result);

                case KNIGHT ->
                        stepMoves(
                                square,
                                piece,
                                KNIGHT_DELTAS,
                                result
                        );

                case BISHOP ->
                        slideMoves(
                                square,
                                piece,
                                DIAGONALS,
                                result
                        );

                case ROOK ->
                        slideMoves(
                                square,
                                piece,
                                ORTHOGONALS,
                                result
                        );

                case QUEEN -> {
                    slideMoves(
                            square,
                            piece,
                            DIAGONALS,
                            result
                    );

                    slideMoves(
                            square,
                            piece,
                            ORTHOGONALS,
                            result
                    );
                }

                case KING ->
                        kingMoves(square, piece, result);
            }
        }

        return result;
    }

    private void stepMoves(
            int from,
            Piece movingPiece,
            int[][] deltas,
            List<Move> result
    ) {
        int fromFile = Squares.file(from);
        int fromRank = Squares.rank(from);

        for (int[] delta : deltas) {
            int file = fromFile + delta[0];
            int rank = fromRank + delta[1];

            if (!Squares.valid(file, rank)) {
                continue;
            }

            int to = Squares.of(file, rank);
            Piece target = squares[to];

            if (target == null) {
                result.add(Move.of(from, to));
            } else if (canCapture(movingPiece, target)) {
                result.add(Move.of(from, to));
            }
        }
    }

    private void slideMoves(
            int from,
            Piece movingPiece,
            int[][] directions,
            List<Move> result
    ) {
        int fromFile = Squares.file(from);
        int fromRank = Squares.rank(from);

        for (int[] direction : directions) {
            int file = fromFile;
            int rank = fromRank;

            while (true) {
                file += direction[0];
                rank += direction[1];

                if (!Squares.valid(file, rank)) {
                    break;
                }

                int to = Squares.of(file, rank);
                Piece target = squares[to];

                if (target == null) {
                    result.add(Move.of(from, to));
                    continue;
                }

                if (canCapture(movingPiece, target)) {
                    result.add(Move.of(from, to));
                }

                break;
            }
        }
    }

    private boolean canCapture(
            Piece movingPiece,
            Piece target
    ) {
        return target.color() != movingPiece.color()
                && target.type() != PieceType.KING;
    }

    private void pawnMoves(
            int from,
            Piece pawn,
            List<Move> result
    ) {
        int direction = pawn.color() == Color.WHITE
                ? 1
                : -1;

        int startingRank = pawn.color() == Color.WHITE
                ? 1
                : 6;

        int promotionRank = pawn.color() == Color.WHITE
                ? 7
                : 0;

        int fromFile = Squares.file(from);
        int fromRank = Squares.rank(from);

        int oneRankForward = fromRank + direction;

        if (Squares.valid(fromFile, oneRankForward)) {
            int oneForward = Squares.of(
                    fromFile,
                    oneRankForward
            );

            if (squares[oneForward] == null) {
                addPawnMove(
                        result,
                        from,
                        oneForward,
                        promotionRank
                );

                int twoRanksForward =
                        fromRank + 2 * direction;

                if (fromRank == startingRank
                        && Squares.valid(
                        fromFile,
                        twoRanksForward
                )) {
                    int twoForward = Squares.of(
                            fromFile,
                            twoRanksForward
                    );

                    if (squares[twoForward] == null) {
                        result.add(
                                Move.of(from, twoForward)
                        );
                    }
                }
            }
        }

        for (int deltaFile : new int[]{-1, 1}) {
            int targetFile = fromFile + deltaFile;

            if (!Squares.valid(
                    targetFile,
                    oneRankForward
            )) {
                continue;
            }

            int targetSquare = Squares.of(
                    targetFile,
                    oneRankForward
            );

            Piece target = squares[targetSquare];

            if (target != null
                    && canCapture(pawn, target)) {
                addPawnMove(
                        result,
                        from,
                        targetSquare,
                        promotionRank
                );
            } else if (target == null
                    && targetSquare == epSquare
                    && canCaptureEnPassant(
                    from,
                    targetSquare,
                    pawn
            )) {
                result.add(
                        Move.of(from, targetSquare)
                );
            }
        }
    }

    private boolean canCaptureEnPassant(
            int from,
            int to,
            Piece pawn
    ) {
        int capturedSquare = Squares.of(
                Squares.file(to),
                Squares.rank(from)
        );

        Piece capturedPawn = squares[capturedSquare];

        return capturedPawn != null
                && capturedPawn.type() == PieceType.PAWN
                && capturedPawn.color() != pawn.color();
    }

    private void addPawnMove(
            List<Move> result,
            int from,
            int to,
            int promotionRank
    ) {
        if (Squares.rank(to) == promotionRank) {
            result.add(
                    new Move(
                            from,
                            to,
                            PieceType.QUEEN
                    )
            );

            result.add(
                    new Move(
                            from,
                            to,
                            PieceType.ROOK
                    )
            );

            result.add(
                    new Move(
                            from,
                            to,
                            PieceType.BISHOP
                    )
            );

            result.add(
                    new Move(
                            from,
                            to,
                            PieceType.KNIGHT
                    )
            );
        } else {
            result.add(Move.of(from, to));
        }
    }

    private void kingMoves(
            int from,
            Piece king,
            List<Move> result
    ) {
        int fromFile = Squares.file(from);
        int fromRank = Squares.rank(from);

        for (int deltaFile = -1;
             deltaFile <= 1;
             deltaFile++) {

            for (int deltaRank = -1;
                 deltaRank <= 1;
                 deltaRank++) {

                if (deltaFile == 0
                        && deltaRank == 0) {
                    continue;
                }

                int file = fromFile + deltaFile;
                int rank = fromRank + deltaRank;

                if (!Squares.valid(file, rank)) {
                    continue;
                }

                int to = Squares.of(file, rank);
                Piece target = squares[to];

                if (target == null) {
                    result.add(Move.of(from, to));
                } else if (canCapture(king, target)) {
                    result.add(Move.of(from, to));
                }
            }
        }

        int homeRank = king.color() == Color.WHITE
                ? 0
                : 7;

        if (fromFile != 4 || fromRank != homeRank) {
            return;
        }

        Color enemy = king.color().flip();

        if (isAttacked(from, enemy)) {
            return;
        }

        boolean canCastleKingside =
                king.color() == Color.WHITE
                        ? whiteKingside
                        : blackKingside;

        if (canCastleKingside
                && squares[Squares.of(5, homeRank)] == null
                && squares[Squares.of(6, homeRank)] == null
                && rookAt(
                7,
                homeRank,
                king.color()
        )
                && !isAttacked(
                Squares.of(5, homeRank),
                enemy
        )
                && !isAttacked(
                Squares.of(6, homeRank),
                enemy
        )) {
            result.add(
                    Move.of(
                            from,
                            Squares.of(6, homeRank)
                    )
            );
        }

        boolean canCastleQueenside =
                king.color() == Color.WHITE
                        ? whiteQueenside
                        : blackQueenside;

        if (canCastleQueenside
                && squares[Squares.of(1, homeRank)] == null
                && squares[Squares.of(2, homeRank)] == null
                && squares[Squares.of(3, homeRank)] == null
                && rookAt(
                0,
                homeRank,
                king.color()
        )
                && !isAttacked(
                Squares.of(3, homeRank),
                enemy
        )
                && !isAttacked(
                Squares.of(2, homeRank),
                enemy
        )) {
            result.add(
                    Move.of(
                            from,
                            Squares.of(2, homeRank)
                    )
            );
        }
    }

    private boolean rookAt(
            int file,
            int rank,
            Color color
    ) {
        Piece piece = squares[Squares.of(file, rank)];

        return piece != null
                && piece.type() == PieceType.ROOK
                && piece.color() == color;
    }

    public Position makeMove(Move move) {
        Piece movingPiece = squares[move.from()];

        if (movingPiece == null) {
            throw new IllegalArgumentException(
                    "Nessun pezzo sulla casella "
                            + Squares.name(move.from())
            );
        }

        Piece[] nextSquares = squares.clone();
        Piece capturedPiece = nextSquares[move.to()];

        boolean enPassantCapture =
                movingPiece.type() == PieceType.PAWN
                        && move.to() == epSquare
                        && capturedPiece == null;

        if (enPassantCapture) {
            int capturedSquare = Squares.of(
                    Squares.file(move.to()),
                    Squares.rank(move.from())
            );

            capturedPiece = nextSquares[capturedSquare];
            nextSquares[capturedSquare] = null;
        }

        nextSquares[move.to()] = movingPiece;
        nextSquares[move.from()] = null;

        boolean castlingMove =
                movingPiece.type() == PieceType.KING
                        && Math.abs(
                        Squares.file(move.to())
                                - Squares.file(move.from())
                ) == 2;

        if (castlingMove) {
            int rank = Squares.rank(move.from());

            if (Squares.file(move.to()) == 6) {
                nextSquares[Squares.of(5, rank)] =
                        nextSquares[Squares.of(7, rank)];

                nextSquares[Squares.of(7, rank)] = null;
            } else {
                nextSquares[Squares.of(3, rank)] =
                        nextSquares[Squares.of(0, rank)];

                nextSquares[Squares.of(0, rank)] = null;
            }
        }

        if (move.promotion() != null) {
            nextSquares[move.to()] = new Piece(
                    move.promotion(),
                    movingPiece.color()
            );
        }

        int nextEpSquare = -1;

        if (movingPiece.type() == PieceType.PAWN
                && Math.abs(
                Squares.rank(move.to())
                        - Squares.rank(move.from())
        ) == 2) {
            nextEpSquare = Squares.of(
                    Squares.file(move.from()),
                    (
                            Squares.rank(move.from())
                                    + Squares.rank(move.to())
                    ) / 2
            );
        }

        boolean nextWhiteKingside =
                whiteKingside;

        boolean nextWhiteQueenside =
                whiteQueenside;

        boolean nextBlackKingside =
                blackKingside;

        boolean nextBlackQueenside =
                blackQueenside;

        if (movingPiece.type() == PieceType.KING) {
            if (movingPiece.color() == Color.WHITE) {
                nextWhiteKingside = false;
                nextWhiteQueenside = false;
            } else {
                nextBlackKingside = false;
                nextBlackQueenside = false;
            }
        }

        if (movingPiece.type() == PieceType.ROOK) {
            if (move.from() == Squares.of(0, 0)) {
                nextWhiteQueenside = false;
            }

            if (move.from() == Squares.of(7, 0)) {
                nextWhiteKingside = false;
            }

            if (move.from() == Squares.of(0, 7)) {
                nextBlackQueenside = false;
            }

            if (move.from() == Squares.of(7, 7)) {
                nextBlackKingside = false;
            }
        }

        if (capturedPiece != null
                && capturedPiece.type() == PieceType.ROOK) {
            if (move.to() == Squares.of(0, 0)) {
                nextWhiteQueenside = false;
            }

            if (move.to() == Squares.of(7, 0)) {
                nextWhiteKingside = false;
            }

            if (move.to() == Squares.of(0, 7)) {
                nextBlackQueenside = false;
            }

            if (move.to() == Squares.of(7, 7)) {
                nextBlackKingside = false;
            }
        }

        int nextHalfmoveClock =
                capturedPiece != null
                        || movingPiece.type() == PieceType.PAWN
                        ? 0
                        : halfmoveClock + 1;

        int nextFullmoveNumber =
                sideToMove == Color.BLACK
                        ? fullmoveNumber + 1
                        : fullmoveNumber;

        return new Position(
                nextSquares,
                sideToMove.flip(),
                nextWhiteKingside,
                nextWhiteQueenside,
                nextBlackKingside,
                nextBlackQueenside,
                nextEpSquare,
                nextHalfmoveClock,
                nextFullmoveNumber
        );
    }

    public boolean hasInsufficientMaterial() {
        int knights = 0;
        int lightSquareBishops = 0;
        int darkSquareBishops = 0;

        for (int square = 0;
             square < 64;
             square++) {

            Piece piece = squares[square];

            if (piece == null
                    || piece.type() == PieceType.KING) {
                continue;
            }

            switch (piece.type()) {
                case PAWN, ROOK, QUEEN -> {
                    return false;
                }

                case KNIGHT ->
                        knights++;

                case BISHOP -> {
                    boolean lightSquare =
                            (
                                    Squares.file(square)
                                            + Squares.rank(square)
                            ) % 2 == 0;

                    if (lightSquare) {
                        lightSquareBishops++;
                    } else {
                        darkSquareBishops++;
                    }
                }

                default -> {
                }
            }
        }

        int bishops =
                lightSquareBishops
                        + darkSquareBishops;

        if (knights == 0 && bishops == 0) {
            return true;
        }

        if (knights == 1 && bishops == 0) {
            return true;
        }

        if (knights == 0 && bishops == 1) {
            return true;
        }

        return knights == 0
                && bishops > 0
                && (
                lightSquareBishops == 0
                        || darkSquareBishops == 0
        );
    }

    public long perft(int depth) {
        if (depth <= 0) {
            return 1L;
        }

        List<Move> moves = legalMoves();

        if (depth == 1) {
            return moves.size();
        }

        long nodes = 0L;

        for (Move move : moves) {
            nodes += makeMove(move).perft(depth - 1);
        }

        return nodes;
    }
}
