
package com.example.chessmod.engine;

public final class Squares {

    private Squares() {
    }

    public static int file(int square) {
        return square & 7;
    }

    public static int rank(int square) {
        return square >> 3;
    }

    public static int of(int file, int rank) {
        return rank * 8 + file;
    }

    public static boolean valid(int file, int rank) {
        return file >= 0
                && file < 8
                && rank >= 0
                && rank < 8;
    }

    public static String name(int square) {
        if (square < 0 || square > 63) {
            return "-";
        }

        return ""
                + (char) ('a' + file(square))
                + (char) ('1' + rank(square));
    }

    public static int parse(String text) {
        if (text == null || text.length() != 2) {
            return -1;
        }

        int file = text.charAt(0) - 'a';
        int rank = text.charAt(1) - '1';

        if (!valid(file, rank)) {
            return -1;
        }

        return of(file, rank);
    }
}
