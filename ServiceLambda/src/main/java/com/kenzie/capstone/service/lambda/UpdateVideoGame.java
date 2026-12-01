package com.kenzie.capstone.service.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.kenzie.capstone.service.VideoGameService;
import com.kenzie.capstone.service.converter.JsonStringToVideoGameConverter;
import com.kenzie.capstone.service.exceptions.InvalidGameException;
import com.kenzie.capstone.service.model.VideoGameRequest;

import java.util.function.Supplier;

/**
 * POST /games/upvote/{name}. Updates a game. The name in the path wins over any
 * name in the body, so a body cannot rename or overwrite a different game.
 */
public class UpdateVideoGame implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
    private final Supplier<VideoGameService> service;
    private final JsonStringToVideoGameConverter converter = new JsonStringToVideoGameConverter();

    public UpdateVideoGame() {
        this(ApiResponses.DEFAULT_SERVICE);
    }

    UpdateVideoGame(Supplier<VideoGameService> service) {
        this.service = service;
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent input, Context context) {
        try {
            VideoGameRequest request = converter.convert(input == null ? null : input.getBody());
            String name = ApiResponses.pathName(input).orElse(request.getName());
            request.setName(name);
            return ApiResponses.ok(service.get().updateVideoGame(name, request));
        } catch (InvalidGameException e) {
            return ApiResponses.error(e);
        }
    }
}
