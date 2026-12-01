package com.kenzie.appserver.service;

import com.kenzie.appserver.controller.model.VideoGameResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameRankingTest {

    static VideoGameResponse game(String name, int up, int down) {
        return new VideoGameResponse(name, Set.of("PC"), "desc", up, down, up + down, null);
    }

    private static List<String> names(List<VideoGameResponse> games) {
        return games.stream().map(VideoGameResponse::name).toList();
    }

    @Test
    void highestToLowest_ordersByUpVotesDescending() {
        List<VideoGameResponse> games = List.of(game("A", 1, 0), game("B", 9, 0), game("C", 5, 0));

        assertEquals(List.of("B", "C", "A"), names(GameRanking.highestToLowest(games)));
    }

    @Test
    void highestToLowest_tieOnUpVotes_fewerDownVotesWins() {
        List<VideoGameResponse> games = List.of(game("A", 5, 4), game("B", 5, 1));

        assertEquals(List.of("B", "A"), names(GameRanking.highestToLowest(games)));
    }

    @Test
    void highestToLowest_fullTie_sortsByNameIgnoringCase() {
        List<VideoGameResponse> games = List.of(game("zelda", 3, 1), game("Apex", 3, 1), game("mario", 3, 1));

        assertEquals(List.of("Apex", "mario", "zelda"), names(GameRanking.highestToLowest(games)));
    }

    @Test
    void lowestToHighest_isReverseRankingButKeepsNameTieBreak() {
        List<VideoGameResponse> games = List.of(
                game("B", 5, 1), game("A", 5, 4), game("C", 1, 0), game("D", 1, 0));

        assertEquals(List.of("C", "D", "A", "B"), names(GameRanking.lowestToHighest(games)));
    }

    @Test
    void top_returnsAtMostLimit() {
        List<VideoGameResponse> games = List.of(
                game("A", 1, 0), game("B", 2, 0), game("C", 3, 0),
                game("D", 4, 0), game("E", 5, 0), game("F", 6, 0), game("G", 7, 0));

        assertEquals(List.of("G", "F", "E", "D", "C"), names(GameRanking.top(games, 5)));
    }

    @Test
    void top_withFewerGamesThanLimit_returnsAll() {
        List<VideoGameResponse> games = List.of(game("A", 1, 0), game("B", 2, 0));

        assertEquals(List.of("B", "A"), names(GameRanking.top(games, 5)));
    }

    @Test
    void top_emptyList_returnsEmpty() {
        assertTrue(GameRanking.top(List.of(), 5).isEmpty());
    }

    @Test
    void top_negativeLimit_throws() {
        assertThrows(IllegalArgumentException.class, () -> GameRanking.top(List.of(), -1));
    }

    @Test
    void byName_putsMissingNamesLast() {
        List<VideoGameResponse> games = List.of(game(null, 0, 0), game("b", 0, 0), game("A", 0, 0));

        List<String> sorted = names(GameRanking.byName(games));

        assertEquals("A", sorted.get(0));
        assertEquals("b", sorted.get(1));
        assertEquals(null, sorted.get(2));
    }

    @Test
    void score_isUpMinusDown() {
        assertEquals(-3, game("A", 2, 5).score());
    }
}
