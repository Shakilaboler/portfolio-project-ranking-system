package com.kenzie.capstone.service.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.kenzie.capstone.service.VideoGameService;
import com.kenzie.capstone.service.exceptions.InvalidGameException;

import java.util.function.Supplier;

/** DELETE /games/{name}. Returns true when the game was deleted, 404 when it does not exist. */
public class DeleteVideoGame implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
    private final Supplier<VideoGameService> service;

    public DeleteVideoGame() {
        this(ApiResponses.DEFAULT_SERVICE);
    }

    DeleteVideoGame(Supplier<VideoGameService> service) {
        this.service = service;
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent input, Context context) {
        try {
            String name = ApiResponses.pathName(input)
                    .orElseThrow(() -> new InvalidGameException("Request must contain a valid video game name"));
            return ApiResponses.ok(service.get().deleteVideoGame(name));
        } catch (InvalidGameException e) {
            return ApiResponses.error(e);
        }
    }
}
