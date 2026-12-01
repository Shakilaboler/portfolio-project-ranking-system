package com.kenzie.capstone.service.converter;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.kenzie.capstone.service.exceptions.InvalidGameException;
import com.kenzie.capstone.service.model.VideoGameRequest;

/**
 * Turns a Lambda request body into a {@link VideoGameRequest}.
 */
public class JsonStringToVideoGameConverter {
    private static final Gson GSON = new Gson();

    public VideoGameRequest convert(String body) {
        if (body == null || body.isBlank()) {
            throw new InvalidGameException("Request body must not be empty");
        }
        VideoGameRequest request;
        try {
            request = GSON.fromJson(body, VideoGameRequest.class);
        } catch (JsonParseException e) {
            throw new InvalidGameException("Request body is not valid video game JSON");
        }
        if (request == null) {
            throw new InvalidGameException("Request body must not be empty");
        }
        return request;
    }
}
