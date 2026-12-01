package com.kenzie.capstone.service.exceptions;

/**
 * Thrown when a game with the same name already exists. Maps to HTTP 409.
 */
public class DuplicateGameException extends InvalidGameException {

    public DuplicateGameException(String name) {
        super("Game with name " + name + " already exists");
    }

    @Override
    public String errorType() {
        return "duplicate_game";
    }

    @Override
    public int statusCode() {
        return 409;
    }
}
