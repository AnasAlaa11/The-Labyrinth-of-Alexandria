package com.alexu.cse223.labyrinth.facade;

public final class ConflictException extends RuntimeException {

    /**
     * Creates an application exception for an operation that conflicts with game lifecycle state.
     * @param message client-safe explanation mapped to the REST problem detail
     */
    public ConflictException(String message) {
        super(message);
    }
}
