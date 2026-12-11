package com.alexu.cse223.labyrinth.facade;

public final class InvalidRequestException extends RuntimeException {

    /**
     * Creates an application exception for a rejected request value or move.
     * @param message client-safe explanation mapped to a 400 problem detail
     */
    public InvalidRequestException(String message) {
        super(message);
    }
}
