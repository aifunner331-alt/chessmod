package com.example.chessmod.game;

import com.example.chessmod.engine.Color;
import com.example.chessmod.engine.Game;
import java.util.UUID;

public final class ChessMatch {

    private final UUID white;
    private final UUID black;

    private final String whiteName;
    private final String blackName;

    private final Game game = new Game();

    private UUID drawOfferBy;

    public ChessMatch(
            UUID white,
            String whiteName,
            UUID black,
            String blackName
    ) {
        this.white = white;
        this.whiteName = whiteName;
        this.black = black;
        this.blackName = blackName;
    }

    public UUID white() {
        return white;
    }

    public UUID black() {
        return black;
    }

    public String whiteName() {
        return whiteName;
    }

    public String blackName() {
        return blackName;
    }

    public Game game() {
        return game;
    }

    public boolean contains(UUID player) {
        return white.equals(player) || black.equals(player);
    }

    public Color colorOf(UUID player) {
        if (white.equals(player)) {
            return Color.WHITE;
        }

        if (black.equals(player)) {
            return Color.BLACK;
        }

        return null;
    }

    public UUID opponentOf(UUID player) {
        if (white.equals(player)) {
            return black;
        }

        if (black.equals(player)) {
            return white;
        }

        return null;
    }

    public String nameOf(Color color) {
        return color == Color.WHITE
                ? whiteName
                : blackName;
    }

    public UUID drawOfferBy() {
        return drawOfferBy;
    }

    public void setDrawOfferBy(UUID player) {
        this.drawOfferBy = player;
    }

    public void clearDrawOffer() {
        this.drawOfferBy = null;
    }
}
