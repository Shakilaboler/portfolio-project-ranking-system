package com.kenzie.appserver.controller;

import com.kenzie.appserver.controller.model.CreateVideoGameRequest;
import com.kenzie.appserver.controller.model.VideoGameResponse;
import com.kenzie.appserver.service.VideoGameService;
import com.kenzie.capstone.service.client.ApiGatewayException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VideoGameController.class)
class VideoGameControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private VideoGameService service;

    private static final VideoGameResponse HALO = new VideoGameResponse(
            "Halo Infinite", Set.of("PC"), "Shooter", 3, 1, 4, "img");

    @Test
    void getGame_found_returnsJsonWithFrontendFieldNames() throws Exception {
        when(service.findByName("Halo Infinite")).thenReturn(Optional.of(HALO));

        mvc.perform(get("/games/{name}", "Halo Infinite"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Halo Infinite"))
                .andExpect(jsonPath("$.Description").value("Shooter"))
                .andExpect(jsonPath("$.UpwardVote").value(3))
                .andExpect(jsonPath("$.DownwardVote").value(1))
                .andExpect(jsonPath("$.TotalVote").value(4))
                .andExpect(jsonPath("$.Consoles[0]").value("PC"));
    }

    @Test
    void getGame_missing_returns404() throws Exception {
        when(service.findByName("Nope")).thenReturn(Optional.empty());

        mvc.perform(get("/games/Nope")).andExpect(status().isNotFound());
    }

    @Test
    void create_valid_returns201WithEncodedLocation() throws Exception {
        when(service.addNewVideoGame(any())).thenReturn(HALO);

        mvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Halo Infinite\",\"Description\":\"Shooter\","
                                + "\"Consoles\":[\"PC\"],\"UpwardVote\":3,\"DownwardVote\":1,\"TotalVote\":999}"))
                .andExpect(status().isCreated())
                // The old code used URLEncoder, which turned the space into "+".
                .andExpect(header().string("Location", "/games/Halo%20Infinite"))
                .andExpect(jsonPath("$.TotalVote").value(4));
    }

    @Test
    void create_missingFields_returns400WithMessages() throws Exception {
        mvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"Consoles\":[],\"UpwardVote\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorType").value("invalid_request"))
                .andExpect(jsonPath("$.message", containsString("name is required")))
                .andExpect(jsonPath("$.message", containsString("Consoles must list at least one console")))
                .andExpect(jsonPath("$.message", containsString("UpwardVote cannot be negative")));
        verify(service, never()).addNewVideoGame(any(CreateVideoGameRequest.class));
    }

    @Test
    void create_badJson_returns400() throws Exception {
        mvc.perform(post("/games").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is not valid JSON"));
    }

    @Test
    void create_duplicate_returns409() throws Exception {
        when(service.addNewVideoGame(any())).thenThrow(new ApiGatewayException("exists", 409));

        mvc.perform(post("/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Halo\",\"Description\":\"d\",\"Consoles\":[\"PC\"]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorType").value("duplicate_game"));
    }

    @Test
    void backendDown_returns502() throws Exception {
        when(service.listAllVideoGames()).thenThrow(new ApiGatewayException("timeout"));

        mvc.perform(get("/games/all"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorType").value("service_unavailable"));
    }

    @Test
    void update_missing_returns404() throws Exception {
        when(service.updateVideoGame(eq("Nope"), any())).thenReturn(Optional.empty());

        mvc.perform(put("/games/Nope").contentType(MediaType.APPLICATION_JSON).content("{\"UpwardVote\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_negativeVotes_returns400() throws Exception {
        mvc.perform(put("/games/Halo").contentType(MediaType.APPLICATION_JSON).content("{\"DownwardVote\":-2}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void upvote_returnsUpdatedGame() throws Exception {
        when(service.addUpvote("Halo Infinite")).thenReturn(Optional.of(HALO));

        mvc.perform(put("/games/{name}/upvote", "Halo Infinite"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.UpwardVote").value(3));
    }

    @Test
    void delete_existing_returns204_missing_returns404() throws Exception {
        when(service.deleteVideoGame("Halo")).thenReturn(true);
        when(service.deleteVideoGame("Nope")).thenReturn(false);

        mvc.perform(delete("/games/Halo")).andExpect(status().isNoContent());
        mvc.perform(delete("/games/Nope")).andExpect(status().isNotFound());
    }

    @Test
    void leaderboard_empty_returns204() throws Exception {
        when(service.top5RatingLeaderboard()).thenReturn(List.of());

        mvc.perform(get("/games/leaderboard/top5")).andExpect(status().isNoContent());
    }

    @Test
    void suggestion_noGames_returns204() throws Exception {
        when(service.gamingSuggestion()).thenReturn(Optional.empty());

        mvc.perform(get("/games/suggestion")).andExpect(status().isNoContent());
    }
}
