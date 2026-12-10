
package com.example.chessmod.engine;

public record Piece(PieceType type, Color color) {

    public char fenChar() {
        return color == Color.WHITE
                ? type.letter
                : Character.toLowerCase(type.letter);
    }

    public static Piece fromFen(char value) {
        PieceType type = PieceType.fromLetter(value);

        if (type == null) {
            return null;
        }

        Color color = Character.isUpperCase(value)
                ? Color.WHITE
                : Color.BLACK;

        return new Piece(type, color);
    }
}
