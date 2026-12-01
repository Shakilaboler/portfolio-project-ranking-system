package com.kenzie.capstone.service.lambda;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.google.gson.Gson;
import com.kenzie.capstone.service.VideoGameService;
import com.kenzie.capstone.service.dependency.DaggerServiceComponent;
import com.kenzie.capstone.service.exceptions.InvalidGameException;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Shared helpers for the Lambda handlers: JSON responses, error mapping and
 * reading the game name from the path.
 */
final class ApiResponses {
    static final Gson GSON = new Gson();
    private static final Map<String, String> JSON_HEADERS = Map.of("Content-Type", "application/json");

    /** Builds the Dagger graph once per Lambda container, not once per request. */
    static final Supplier<VideoGameService> DEFAULT_SERVICE = new Supplier<>() {
        private VideoGameService service;

        @Override
        public synchronized VideoGameService get() {
            if (service == null) {
                service = DaggerServiceComponent.create().provideVideoGameService();
            }
            return service;
        }
    };

    private ApiResponses() {
    }

    static APIGatewayProxyResponseEvent ok(Object body) {
        return json(200, body);
    }

    static APIGatewayProxyResponseEvent error(InvalidGameException e) {
        return json(e.statusCode(), e.errorPayload());
    }

    static APIGatewayProxyResponseEvent json(int status, Object body) {
        return new APIGatewayProxyResponseEvent()
                .withStatusCode(status)
                .withHeaders(JSON_HEADERS)
                .withBody(GSON.toJson(body));
    }

    /** Reads and URL-decodes the {name} path parameter, if there is one. */
    static Optional<String> pathName(APIGatewayProxyRequestEvent input) {
        if (input == null || input.getPathParameters() == null) {
            return Optional.empty();
        }
        String raw = input.getPathParameters().get("name");
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(URLDecoder.decode(raw, StandardCharsets.UTF_8));
    }
}
