package com.kenzie.capstone.service.lambda;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.kenzie.capstone.service.VideoGameService;
import com.kenzie.capstone.service.exceptions.DuplicateGameException;
import com.kenzie.capstone.service.exceptions.GameNotFoundException;
import com.kenzie.capstone.service.model.VideoGameRequest;
import com.kenzie.capstone.service.model.VideoGameResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HandlerTest {
    private VideoGameService service;

    @BeforeEach
    void setup() {
        service = mock(VideoGameService.class);
    }

    private static APIGatewayProxyRequestEvent withName(String encodedName) {
        return new APIGatewayProxyRequestEvent().withPathParameters(Map.of("name", encodedName));
    }

    private static VideoGameResponse game(String name) {
        VideoGameResponse response = new VideoGameResponse();
        response.setName(name);
        return response;
    }

    @Test
    void get_decodesPathName() {
        when(service.getVideoGame("Halo Infinite")).thenReturn(game("Halo Infinite"));

        APIGatewayProxyResponseEvent response =
                new GetVideoGame(() -> service).handleRequest(withName("Halo%20Infinite"), null);

        assertEquals(200, response.getStatusCode());
        assertTrue(response.getBody().contains("Halo Infinite"));
    }

    @Test
    void get_noPathParameters_is400NotACrash() {
        APIGatewayProxyResponseEvent response =
                new GetVideoGame(() -> service).handleRequest(new APIGatewayProxyRequestEvent(), null);

        assertEquals(400, response.getStatusCode());
    }

    @Test
    void get_missingGame_is404() {
        when(service.getVideoGame("Nope")).thenThrow(new GameNotFoundException("Nope"));

        assertEquals(404, new GetVideoGame(() -> service).handleRequest(withName("Nope"), null).getStatusCode());
    }

    @Test
    void getAll_emptyTable_is200WithEmptyList() {
        // The old handler answered 400 "No Games", which made the web app fail with a 500.
        when(service.getAllVideoGames()).thenReturn(List.of());

        APIGatewayProxyResponseEvent response = new GetAllVideoGames(() -> service).handleRequest(null, null);

        assertEquals(200, response.getStatusCode());
        assertEquals("[]", response.getBody());
    }

    @Test
    void add_duplicate_is409() {
        when(service.addVideoGame(any())).thenThrow(new DuplicateGameException("Halo"));
        APIGatewayProxyRequestEvent input = new APIGatewayProxyRequestEvent().withBody("{\"name\":\"Halo\"}");

        assertEquals(409, new AddVideoGame(() -> service).handleRequest(input, null).getStatusCode());
    }

    @Test
    void add_malformedJson_is400() {
        APIGatewayProxyRequestEvent input = new APIGatewayProxyRequestEvent().withBody("{oops");

        assertEquals(400, new AddVideoGame(() -> service).handleRequest(input, null).getStatusCode());
        verify(service, never()).addVideoGame(any());
    }

    @Test
    void delete_usesPathNameNotBody() {
        // The old handler read the name from the body, which held a JSON string with quotes.
        when(service.deleteVideoGame("Halo Infinite")).thenReturn(true);

        APIGatewayProxyResponseEvent response = new DeleteVideoGame(() -> service)
                .handleRequest(withName("Halo%20Infinite").withBody("\"ignored\""), null);

        assertEquals(200, response.getStatusCode());
        assertEquals("true", response.getBody());
    }

    @Test
    void update_pathNameOverridesBodyName() {
        when(service.updateVideoGame(eq("Halo"), any())).thenReturn(game("Halo"));
        APIGatewayProxyRequestEvent input = withName("Halo").withBody("{\"name\":\"Other\",\"upwardVote\":2}");

        APIGatewayProxyResponseEvent response = new UpdateVideoGame(() -> service).handleRequest(input, null);

        ArgumentCaptor<VideoGameRequest> sent = ArgumentCaptor.forClass(VideoGameRequest.class);
        verify(service).updateVideoGame(eq("Halo"), sent.capture());
        assertEquals("Halo", sent.getValue().getName());
        assertEquals(200, response.getStatusCode());
    }

    @Test
    void responses_areJson() {
        when(service.getAllVideoGames()).thenReturn(List.of());

        APIGatewayProxyResponseEvent response = new GetAllVideoGames(() -> service).handleRequest(null, null);

        assertEquals("application/json", response.getHeaders().get("Content-Type"));
    }
}
