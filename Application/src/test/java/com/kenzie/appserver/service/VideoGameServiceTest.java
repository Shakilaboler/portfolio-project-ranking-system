package com.kenzie.appserver.service;

import com.kenzie.appserver.controller.model.CreateVideoGameRequest;
import com.kenzie.appserver.controller.model.UpdateVideoGameRequest;
import com.kenzie.appserver.controller.model.VideoGameResponse;
import com.kenzie.capstone.service.client.VideoGameServiceClient;
import com.kenzie.capstone.service.model.VideoGameRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VideoGameServiceTest {
    private VideoGameServiceClient client;
    private Random random;
    private VideoGameService service;

    @BeforeEach
    void setup() {
        client = mock(VideoGameServiceClient.class);
        random = mock(Random.class);
        service = new VideoGameService(client, random);
    }

    private static com.kenzie.capstone.service.model.VideoGameResponse stored(String name, int up, int down) {
        var game = new com.kenzie.capstone.service.model.VideoGameResponse();
        game.setName(name);
        game.setDescription("About " + name);
        game.setConsoles(Set.of("PC"));
        game.setImage("img");
        game.setUpwardVote(up);
        game.setDownwardVote(down);
        game.setTotalVote(999); // stale value on purpose; the service recomputes it
        return game;
    }

    private void storeGames(com.kenzie.capstone.service.model.VideoGameResponse... games) {
        when(client.getAllVideoGames()).thenReturn(List.of(games));
    }

    @Test
    void findByName_found_mapsAllFieldsAndRecomputesTotal() {
        when(client.getVideoGame("Halo")).thenReturn(Optional.of(stored("Halo", 3, 2)));

        VideoGameResponse game = service.findByName("Halo").orElseThrow();

        assertEquals("Halo", game.name());
        assertEquals("About Halo", game.description());
        assertEquals(Set.of("PC"), game.consoles());
        assertEquals(3, game.upwardVote());
        assertEquals(2, game.downwardVote());
        assertEquals(5, game.totalVote());
    }

    @Test
    void findByName_missing_isEmpty() {
        when(client.getVideoGame("Nope")).thenReturn(Optional.empty());

        assertTrue(service.findByName("Nope").isEmpty());
    }

    @Test
    void listAll_sortsByName() {
        storeGames(stored("b", 0, 0), stored("A", 0, 0), stored("c", 0, 0));

        List<String> names = service.listAllVideoGames().stream().map(VideoGameResponse::name).toList();

        assertEquals(List.of("A", "b", "c"), names);
    }

    @Test
    void addNewVideoGame_sendsTrimmedNameAndComputedTotal() {
        when(client.addVideoGame(any())).thenAnswer(call -> {
            VideoGameRequest sent = call.getArgument(0);
            var saved = stored(sent.getName(), sent.getUpwardVote(), sent.getDownwardVote());
            return saved;
        });
        CreateVideoGameRequest request = new CreateVideoGameRequest("  Halo  ", "Shooter", Set.of("PC"), 4, 1, null);

        VideoGameResponse created = service.addNewVideoGame(request);

        ArgumentCaptor<VideoGameRequest> sent = ArgumentCaptor.forClass(VideoGameRequest.class);
        verify(client).addVideoGame(sent.capture());
        assertEquals("Halo", sent.getValue().getName());
        assertEquals(5, sent.getValue().getTotalVote());
        assertEquals("Halo", created.name());
    }

    @Test
    void updateVideoGame_missingFieldsKeepStoredValues() {
        when(client.getVideoGame("Halo")).thenReturn(Optional.of(stored("Halo", 3, 2)));
        when(client.updateVideoGame(eq("Halo"), any())).thenAnswer(call -> {
            VideoGameRequest sent = call.getArgument(1);
            var saved = stored(sent.getName(), sent.getUpwardVote(), sent.getDownwardVote());
            saved.setDescription(sent.getDescription());
            return Optional.of(saved);
        });

        service.updateVideoGame("Halo", new UpdateVideoGameRequest("New text", null, null, 7, null));

        ArgumentCaptor<VideoGameRequest> sent = ArgumentCaptor.forClass(VideoGameRequest.class);
        verify(client).updateVideoGame(eq("Halo"), sent.capture());
        assertEquals("New text", sent.getValue().getDescription());
        assertEquals(Set.of("PC"), sent.getValue().getConsoles());
        assertEquals("img", sent.getValue().getImage());
        assertEquals(3, sent.getValue().getUpwardVote());
        assertEquals(7, sent.getValue().getDownwardVote());
        assertEquals(10, sent.getValue().getTotalVote());
    }

    @Test
    void updateVideoGame_missingGame_isEmptyAndDoesNotWrite() {
        when(client.getVideoGame("Nope")).thenReturn(Optional.empty());

        assertTrue(service.updateVideoGame("Nope", new UpdateVideoGameRequest(null, null, 1, 1, null)).isEmpty());
        verify(client, never()).updateVideoGame(any(), any());
    }

    @Test
    void addUpvote_incrementsUpAndTotalOnly() {
        when(client.getVideoGame("Halo")).thenReturn(Optional.of(stored("Halo", 3, 2)));
        when(client.updateVideoGame(eq("Halo"), any())).thenReturn(Optional.of(stored("Halo", 4, 2)));

        service.addUpvote("Halo");

        ArgumentCaptor<VideoGameRequest> sent = ArgumentCaptor.forClass(VideoGameRequest.class);
        verify(client).updateVideoGame(eq("Halo"), sent.capture());
        assertEquals(4, sent.getValue().getUpwardVote());
        assertEquals(2, sent.getValue().getDownwardVote());
        assertEquals(6, sent.getValue().getTotalVote());
    }

    @Test
    void addDownvote_incrementsDownAndTotalOnly() {
        when(client.getVideoGame("Halo")).thenReturn(Optional.of(stored("Halo", 3, 2)));
        when(client.updateVideoGame(eq("Halo"), any())).thenReturn(Optional.of(stored("Halo", 3, 3)));

        service.addDownvote("Halo");

        ArgumentCaptor<VideoGameRequest> sent = ArgumentCaptor.forClass(VideoGameRequest.class);
        verify(client).updateVideoGame(eq("Halo"), sent.capture());
        assertEquals(3, sent.getValue().getUpwardVote());
        assertEquals(3, sent.getValue().getDownwardVote());
        assertEquals(6, sent.getValue().getTotalVote());
    }

    @Test
    void addUpvote_missingGame_isEmpty() {
        when(client.getVideoGame("Nope")).thenReturn(Optional.empty());

        assertTrue(service.addUpvote("Nope").isEmpty());
    }

    @Test
    void deleteVideoGame_passesThroughClientResult() {
        when(client.deleteVideoGame("Halo")).thenReturn(true);
        when(client.deleteVideoGame("Nope")).thenReturn(false);

        assertTrue(service.deleteVideoGame("Halo"));
        assertFalse(service.deleteVideoGame("Nope"));
    }

    @Test
    void top5_returnsFiveBestInOrder() {
        storeGames(stored("A", 1, 0), stored("B", 2, 0), stored("C", 3, 0), stored("D", 4, 0),
                stored("E", 5, 0), stored("F", 6, 0));

        List<String> names = service.top5RatingLeaderboard().stream().map(VideoGameResponse::name).toList();

        assertEquals(List.of("F", "E", "D", "C", "B"), names);
    }

    @Test
    void suggestion_noGames_isEmpty() {
        storeGames();

        assertTrue(service.gamingSuggestion().isEmpty());
    }

    @Test
    void suggestion_fewerThan15Games_neverIndexesPastTheList() {
        // The old code always called nextInt(15) and crashed with fewer than 15 games.
        storeGames(stored("A", 1, 0), stored("B", 2, 0), stored("C", 3, 0));
        when(random.nextInt(anyInt())).thenAnswer(call -> (int) call.getArgument(0) - 1);

        VideoGameResponse pick = service.gamingSuggestion().orElseThrow();

        verify(random).nextInt(3);
        assertEquals("A", pick.name());
    }

    @Test
    void suggestion_manyGames_picksFromTop15Only() {
        List<com.kenzie.capstone.service.model.VideoGameResponse> games = new ArrayList<>();
        for (int i = 1; i <= 40; i++) {
            games.add(stored("Game" + i, i, 0));
        }
        when(client.getAllVideoGames()).thenReturn(games);
        when(random.nextInt(anyInt())).thenAnswer(call -> (int) call.getArgument(0) - 1);

        VideoGameResponse pick = service.gamingSuggestion().orElseThrow();

        verify(random).nextInt(15);
        assertEquals("Game26", pick.name());
    }
}
