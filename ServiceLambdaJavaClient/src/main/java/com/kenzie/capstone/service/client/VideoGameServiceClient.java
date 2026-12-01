package com.kenzie.capstone.service.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kenzie.capstone.service.client.EndpointUtility.HttpResult;
import com.kenzie.capstone.service.model.VideoGameRequest;
import com.kenzie.capstone.service.model.VideoGameResponse;

import java.util.List;
import java.util.Optional;

/**
 * Java client for the video game Lambda API.
 */
public class VideoGameServiceClient {
    static final String ADD_VIDEOGAME_ENDPOINT = "games";
    static final String VIDEOGAME_ENDPOINT = "games/";
    static final String GET_ALL_VIDEOGAME_ENDPOINT = "games/all";
    static final String UPDATE_VIDEOGAME_ENDPOINT = "games/upvote/";

    private static final int NOT_FOUND = 404;

    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    private final EndpointUtility endpointUtility;

    public VideoGameServiceClient() {
        this(new EndpointUtility());
    }

    public VideoGameServiceClient(EndpointUtility endpointUtility) {
        this.endpointUtility = endpointUtility;
    }

    /** Adds a game. A taken name raises ApiGatewayException with status 409. */
    public VideoGameResponse addVideoGame(VideoGameRequest videoGameRequest) {
        HttpResult result = endpointUtility.post(ADD_VIDEOGAME_ENDPOINT, toJson(videoGameRequest));
        return read(requireSuccess(result, "add game"), VideoGameResponse.class);
    }

    /** Deletes a game. Returns false when the game did not exist. */
    public boolean deleteVideoGame(String name) {
        HttpResult result = endpointUtility.delete(VIDEOGAME_ENDPOINT + EndpointUtility.encodePathSegment(name));
        if (result.statusCode() == NOT_FOUND) {
            return false;
        }
        return read(requireSuccess(result, "delete game"), Boolean.class);
    }

    /** Looks up one game. Empty when the game does not exist. */
    public Optional<VideoGameResponse> getVideoGame(String name) {
        HttpResult result = endpointUtility.get(VIDEOGAME_ENDPOINT + EndpointUtility.encodePathSegment(name));
        if (result.statusCode() == NOT_FOUND) {
            return Optional.empty();
        }
        return Optional.of(read(requireSuccess(result, "get game"), VideoGameResponse.class));
    }

    public List<VideoGameResponse> getAllVideoGames() {
        HttpResult result = endpointUtility.get(GET_ALL_VIDEOGAME_ENDPOINT);
        List<VideoGameResponse> games = read(requireSuccess(result, "list games"), new TypeReference<>() { });
        return games == null ? List.of() : games;
    }

    /** Updates one game. Empty when the game does not exist. */
    public Optional<VideoGameResponse> updateVideoGame(String name, VideoGameRequest videoGameRequest) {
        String endpoint = UPDATE_VIDEOGAME_ENDPOINT + EndpointUtility.encodePathSegment(name);
        HttpResult result = endpointUtility.post(endpoint, toJson(videoGameRequest));
        if (result.statusCode() == NOT_FOUND) {
            return Optional.empty();
        }
        return Optional.of(read(requireSuccess(result, "update game"), VideoGameResponse.class));
    }

    private String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new ApiGatewayException("Unable to serialize request", e);
        }
    }

    private static HttpResult requireSuccess(HttpResult result, String action) {
        if (!result.isSuccess()) {
            throw new ApiGatewayException("Could not " + action + ": status " + result.statusCode()
                    + " " + result.body(), result.statusCode());
        }
        return result;
    }

    private <T> T read(HttpResult result, Class<T> type) {
        try {
            return mapper.readValue(result.body(), type);
        } catch (JsonProcessingException e) {
            throw new ApiGatewayException("Unable to read the API response", e);
        }
    }

    private <T> T read(HttpResult result, TypeReference<T> type) {
        try {
            return mapper.readValue(result.body(), type);
        } catch (JsonProcessingException e) {
            throw new ApiGatewayException("Unable to read the API response", e);
        }
    }
}
