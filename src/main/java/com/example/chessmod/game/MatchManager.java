package com.example.chessmod.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MatchManager {

    private static final Map<UUID, ChessMatch> MATCHES =
            new HashMap<>();

    private static final Map<UUID, UUID> CHALLENGES =
            new HashMap<>();

    private MatchManager() {
    }

    public static ChessMatch matchOf(UUID player) {
        return MATCHES.get(player);
    }

    public static boolean isPlaying(UUID player) {
        return MATCHES.containsKey(player);
    }

    public static void start(ChessMatch match) {
        MATCHES.put(match.white(), match);
        MATCHES.put(match.black(), match);
    }

    public static void end(ChessMatch match) {
        MATCHES.remove(match.white());
        MATCHES.remove(match.black());
    }

    public static void challenge(
            UUID challenger,
            UUID challenged
    ) {
        CHALLENGES.put(challenged, challenger);
    }

    public static UUID challengerOf(UUID challenged) {
        return CHALLENGES.get(challenged);
    }

    public static void clearChallenge(UUID challenged) {
        CHALLENGES.remove(challenged);
    }

    public static void clearChallengesInvolving(
            UUID player
    ) {
        CHALLENGES.remove(player);

        CHALLENGES.entrySet().removeIf(
                entry -> entry.getValue().equals(player)
        );
    }

    public static List<ChessMatch> activeMatches() {
        List<ChessMatch> result = new ArrayList<>();

        for (ChessMatch match : MATCHES.values()) {
            if (!result.contains(match)) {
                result.add(match);
            }
        }

        return result;
    }

    public static void clearAll() {
        MATCHES.clear();
        CHALLENGES.clear();
    }
}
