package com.example.chessmod.engine;

public final class EngineSelfTest {

    private static int failures = 0;

    public static void main(String[] args) {
        check("start d1", Position.start().perft(1), 20);
        check("start d2", Position.start().perft(2), 400);
        check("start d3", Position.start().perft(3), 8902);

        Game g = new Game();
        g.play("e2e4");
        g.play("e7e5");
        g.play("f1c4");
        g.play("b8c6");
        g.play("d1h5");
        g.play("g8f6");
        g.play("h5f7");

        checkBool("scacco matto rilevato", g.status() == Game.Status.CHECKMATE);
        checkBool("vince il Bianco", g.winner() == Color.WHITE);

        System.out.println(failures == 0
                ? "TUTTI I TEST SUPERATI"
                : failures + " TEST FALLITI");

        if (failures > 0) System.exit(1);
    }

    private static void check(String name, long actual, long expected) {
        if (actual == expected) {
            System.out.printf("ok    %-16s %d%n", name, actual);
        } else {
            failures++;
            System.out.printf("FAIL  %-16s atteso %d, ottenuto %d%n", name, expected, actual);
        }
    }

    private static void checkBool(String name, boolean condition) {
        if (condition) {
            System.out.printf("ok    %s%n", name);
        } else {
            failures++;
            System.out.printf("FAIL  %s%n", name);
        }
    }
}
