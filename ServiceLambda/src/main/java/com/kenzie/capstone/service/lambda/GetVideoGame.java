package com.kenzie.capstone.service.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.kenzie.capstone.service.VideoGameService;
import com.kenzie.capstone.service.exceptions.InvalidGameException;

import java.util.function.Supplier;

/** GET /games/{name}. Returns 404 when the game does not exist. */
public class GetVideoGame implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
    private final Supplier<VideoGameService> service;

    public GetVideoGame() {
        this(ApiResponses.DEFAULT_SERVICE);
    }

    GetVideoGame(Supplier<VideoGameService> service) {
        this.service = service;
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent input, Context context) {
        try {
            String name = ApiResponses.pathName(input)
                    .orElseThrow(() -> new InvalidGameException("Request must contain a valid video game name"));
            return ApiResponses.ok(service.get().getVideoGame(name));
        } catch (InvalidGameException e) {
            return ApiResponses.error(e);
        }
    }
}
