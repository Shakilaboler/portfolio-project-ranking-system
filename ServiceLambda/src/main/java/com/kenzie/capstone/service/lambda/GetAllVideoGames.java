package com.kenzie.capstone.service.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.kenzie.capstone.service.VideoGameService;

import java.util.function.Supplier;

/** GET /games/all. An empty table returns 200 with an empty list. */
public class GetAllVideoGames implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
    private final Supplier<VideoGameService> service;

    public GetAllVideoGames() {
        this(ApiResponses.DEFAULT_SERVICE);
    }

    GetAllVideoGames(Supplier<VideoGameService> service) {
        this.service = service;
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent input, Context context) {
        return ApiResponses.ok(service.get().getAllVideoGames());
    }
}
