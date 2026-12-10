
package com.example.chessmod.engine;

public record Move(int from, int to, PieceType promotion) {

    public static Move of(int from, int to) {
        return new Move(from, to, null);
    }

    public String uci() {
        String result = Squares.name(from) + Squares.name(to);

        if (promotion != null) {
            result += Character.toLowerCase(promotion.letter);
        }

        return result;
    }
}
