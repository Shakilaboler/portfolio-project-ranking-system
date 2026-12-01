package com.kenzie.capstone.service;

import com.kenzie.capstone.service.dao.VideoGameDao;
import com.kenzie.capstone.service.exceptions.GameNotFoundException;
import com.kenzie.capstone.service.exceptions.InvalidGameException;
import com.kenzie.capstone.service.model.VideoGameRecord;
import com.kenzie.capstone.service.model.VideoGameRequest;
import com.kenzie.capstone.service.model.VideoGameResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Validation and vote rules added in version 2. */
class VideoGameServiceRulesTest {
    private VideoGameDao dao;
    private VideoGameService service;

    @BeforeEach
    void setup() {
        dao = mock(VideoGameDao.class);
        service = new VideoGameService(dao);
    }

    private static VideoGameRequest validRequest() {
        VideoGameRequest request = new VideoGameRequest();
        request.setName("Halo");
        request.setDescription("Shooter");
        request.setConsoles(Set.of("PC"));
        request.setUpwardVote(4);
        request.setDownwardVote(1);
        request.setTotalVote(999);
        return request;
    }

    private static VideoGameRecord storedHalo() {
        VideoGameRecord record = new VideoGameRecord();
        record.setName("Halo");
        record.setDescription("Shooter");
        record.setConsoles(Set.of("PC"));
        record.setImage("img");
        record.setUpwardVote(3);
        record.setDownwardVote(2);
        record.setTotalVote(5);
        return record;
    }

    @Test
    void add_ignoresCallerTotalAndComputesIt() {
        VideoGameResponse response = service.addVideoGame(validRequest());

        assertEquals(5, response.getTotalVote());
    }

    @Test
    void add_trimsName() {
        VideoGameRequest request = validRequest();
        request.setName("  Halo  ");

        assertEquals("Halo", service.addVideoGame(request).getName());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void add_blankName_isRejected(String name) {
        VideoGameRequest request = validRequest();
        request.setName(name);

        assertThrows(InvalidGameException.class, () -> service.addVideoGame(request));
        verify(dao, never()).addVideoGame(any());
    }

    @Test
    void add_blankDescription_isRejected() {
        VideoGameRequest request = validRequest();
        request.setDescription(" ");

        assertThrows(InvalidGameException.class, () -> service.addVideoGame(request));
    }

    @Test
    void add_noConsoles_isRejectedBeforeDynamoDb() {
        // The old code let DynamoDB fail with "An string set may not be empty".
        VideoGameRequest request = validRequest();
        request.setConsoles(new HashSet<>());

        InvalidGameException e = assertThrows(InvalidGameException.class, () -> service.addVideoGame(request));
        assertEquals("A game must list at least one console", e.getMessage());
        verify(dao, never()).addVideoGame(any());
    }

    @Test
    void add_onlyBlankConsoleNames_isRejected() {
        VideoGameRequest request = validRequest();
        Set<String> consoles = new HashSet<>();
        consoles.add(" ");
        consoles.add(null);
        request.setConsoles(consoles);

        assertThrows(InvalidGameException.class, () -> service.addVideoGame(request));
    }

    @Test
    void add_negativeVotes_isRejected() {
        VideoGameRequest request = validRequest();
        request.setDownwardVote(-1);

        assertThrows(InvalidGameException.class, () -> service.addVideoGame(request));
    }

    @Test
    void update_nullFieldsKeepStoredValues() {
        when(dao.findByName("Halo")).thenReturn(storedHalo());
        when(dao.updateVideoGame(any())).thenAnswer(call -> call.getArgument(0));
        VideoGameRequest request = new VideoGameRequest();
        request.setUpwardVote(10);
        request.setDownwardVote(2);

        VideoGameResponse response = service.updateVideoGame("Halo", request);

        // The old code overwrote description, consoles and image with null here.
        assertEquals("Shooter", response.getDescription());
        assertEquals(Set.of("PC"), response.getConsoles());
        assertEquals("img", response.getImage());
        assertEquals(12, response.getTotalVote());
    }

    @Test
    void update_pathNameWinsOverBodyName() {
        when(dao.findByName("Halo")).thenReturn(storedHalo());
        when(dao.updateVideoGame(any())).thenAnswer(call -> call.getArgument(0));
        VideoGameRequest request = validRequest();
        request.setName("Some Other Game");

        service.updateVideoGame("Halo", request);

        ArgumentCaptor<VideoGameRecord> saved = ArgumentCaptor.forClass(VideoGameRecord.class);
        verify(dao).updateVideoGame(saved.capture());
        assertEquals("Halo", saved.getValue().getName());
    }

    @Test
    void update_nullRequest_isRejected() {
        assertThrows(InvalidGameException.class, () -> service.updateVideoGame("Halo", null));
    }

    @Test
    void get_missing_isNotFound() {
        assertThrows(GameNotFoundException.class, () -> service.getVideoGame("Nope"));
    }

    @Test
    void delete_gameWithoutConsoles_canStillBeDeleted() {
        // The old code refused to delete a game whose console list was missing.
        VideoGameRecord record = storedHalo();
        record.setConsoles(null);
        when(dao.findByName("Halo")).thenReturn(record);
        when(dao.deleteVideoGame(record)).thenReturn(true);

        assertTrue(service.deleteVideoGame("Halo"));
    }

    @Test
    void delete_missing_isNotFound() {
        assertThrows(GameNotFoundException.class, () -> service.deleteVideoGame("Nope"));
    }

    @Test
    void notFound_mapsTo404_duplicateTo409_invalidTo400() {
        assertEquals(404, new GameNotFoundException("x").statusCode());
        assertEquals(409, new com.kenzie.capstone.service.exceptions.DuplicateGameException("x").statusCode());
        assertEquals(400, new InvalidGameException("x").statusCode());
        assertEquals("game_not_found", new GameNotFoundException("x").errorPayload().get("errorType"));
    }
}
