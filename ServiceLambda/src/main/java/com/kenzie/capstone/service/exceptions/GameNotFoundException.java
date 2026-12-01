package com.kenzie.capstone.service.exceptions;

/**
 * Thrown when no game exists with the requested name. Maps to HTTP 404.
 */
public class GameNotFoundException extends InvalidGameException {

    public GameNotFoundException(String name) {
        super("Game with name " + name + " not found");
    }

    @Override
    public String errorType() {
        return "game_not_found";
    }

    @Override
    public int statusCode() {
        return 404;
    }
}
