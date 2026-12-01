package com.kenzie.appserver.service;

import com.kenzie.appserver.controller.model.VideoGameResponse;

import java.util.Comparator;
import java.util.List;

/**
 * Ranking rules for the leaderboards. Pure functions, so they are easy to test.
 *
 * <p>A game ranks higher when it has more up votes. On a tie, fewer down votes ranks higher.
 * On a full tie, games are listed by name (A to Z, ignoring case) so the order never changes
 * between calls.
 */
public final class GameRanking {

    /** Name order that tolerates missing names (they go last). */
    public static final Comparator<VideoGameResponse> BY_NAME = Comparator.comparing(
            VideoGameResponse::name, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    /** Best game first. */
    public static final Comparator<VideoGameResponse> BEST_FIRST = Comparator
            .comparingInt(VideoGameResponse::upwardVote).reversed()
            .thenComparingInt(VideoGameResponse::downwardVote)
            .thenComparing(BY_NAME);

    /** Lowest ranked game first. Ties still list by name A to Z. */
    public static final Comparator<VideoGameResponse> WORST_FIRST = Comparator
            .comparingInt(VideoGameResponse::upwardVote)
            .thenComparing(Comparator.comparingInt(VideoGameResponse::downwardVote).reversed())
            .thenComparing(BY_NAME);

    private GameRanking() {
    }

    public static List<VideoGameResponse> byName(List<VideoGameResponse> games) {
        return games.stream().sorted(BY_NAME).toList();
    }

    public static List<VideoGameResponse> highestToLowest(List<VideoGameResponse> games) {
        return games.stream().sorted(BEST_FIRST).toList();
    }

    public static List<VideoGameResponse> lowestToHighest(List<VideoGameResponse> games) {
        return games.stream().sorted(WORST_FIRST).toList();
    }

    /** The top {@code limit} games. Returns fewer when there are fewer games. */
    public static List<VideoGameResponse> top(List<VideoGameResponse> games, int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("limit cannot be negative");
        }
        return games.stream().sorted(BEST_FIRST).limit(limit).toList();
    }
}
