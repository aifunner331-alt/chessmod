package com.example.chessmod.game;

import com.example.chessmod.engine.Color;
import com.example.chessmod.engine.Piece;
import com.example.chessmod.engine.Position;
import com.example.chessmod.engine.Squares;

public final class BoardRenderer {

    private BoardRenderer() {
    }

    public static String render(
            Position position,
            Color perspective
    ) {
        boolean flip = perspective == Color.BLACK;
        StringBuilder builder = new StringBuilder();

        for (int row = 0; row < 8; row++) {
            int rank = flip
                    ? row
                    : 7 - row;

            builder.append(rank + 1)
                    .append(' ');

            for (int column = 0; column < 8; column++) {
                int file = flip
                        ? 7 - column
                        : column;

                Piece piece = position.pieceAt(
                        Squares.of(file, rank)
                );

                builder.append(
                        piece == null
                                ? '.'
                                : piece.fenChar()
                ).append(' ');
            }

            builder.append('\n');
        }

        builder.append("  ");

        for (int column = 0; column < 8; column++) {
            int file = flip
                    ? 7 - column
                    : column;

            builder.append((char) ('a' + file))
                    .append(' ');
        }

        return builder.toString();
    }
}
