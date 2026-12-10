
package com.example.chessmod.engine;

public enum Color {
    WHITE, BLACK;

    public Color flip() {
        return this == WHITE ? BLACK : WHITE;
    }

    public String italian() {
        return this == WHITE ? "Bianco" : "Nero";
    }
}
