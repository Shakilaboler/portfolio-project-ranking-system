package com.kenzie.capstone.service.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.kenzie.capstone.service.VideoGameService;
import com.kenzie.capstone.service.converter.JsonStringToVideoGameConverter;
import com.kenzie.capstone.service.exceptions.InvalidGameException;

import java.util.function.Supplier;

/** POST /games. Adds a game. Returns 409 if the name is taken. */
public class AddVideoGame implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
    private final Supplier<VideoGameService> service;
    private final JsonStringToVideoGameConverter converter = new JsonStringToVideoGameConverter();

    public AddVideoGame() {
        this(ApiResponses.DEFAULT_SERVICE);
    }

    AddVideoGame(Supplier<VideoGameService> service) {
        this.service = service;
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent input, Context context) {
        try {
            String body = input == null ? null : input.getBody();
            return ApiResponses.ok(service.get().addVideoGame(converter.convert(body)));
        } catch (InvalidGameException e) {
            return ApiResponses.error(e);
        }
    }
}
