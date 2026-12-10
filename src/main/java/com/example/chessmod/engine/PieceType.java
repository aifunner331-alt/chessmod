
package com.example.chessmod.engine;

public enum PieceType {
    PAWN('P'),
    KNIGHT('N'),
    BISHOP('B'),
    ROOK('R'),
    QUEEN('Q'),
    KING('K');

    public final char letter;

    PieceType(char letter) {
        this.letter = letter;
    }

    public static PieceType fromLetter(char value) {
        char upper = Character.toUpperCase(value);

        for (PieceType type : values()) {
            if (type.letter == upper) {
                return type;
            }
        }

        return null;
    }
}
