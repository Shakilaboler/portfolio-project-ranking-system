package com.kenzie.capstone.service.exceptions;

import java.util.Map;

/**
 * Thrown when a request is missing data or has bad data. Maps to HTTP 400.
 */
public class InvalidGameException extends RuntimeException {

    public InvalidGameException(String message) {
        super(message);
    }

    /** The error type sent back to the caller in the JSON body. */
    public String errorType() {
        return "invalid_game";
    }

    /** HTTP status code for this error. */
    public int statusCode() {
        return 400;
    }

    public Map<String, Object> errorPayload() {
        return Map.of(
                "errorType", errorType(),
                "message", String.valueOf(getMessage()));
    }
}
