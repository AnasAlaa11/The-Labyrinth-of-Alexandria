package com.alexu.cse223.labyrinth.facade;

public final class ResourceNotFoundException extends RuntimeException {

    /**
     * Creates an application exception for an unknown maze, level or game resource.
     * @param message client-safe explanation mapped to a 404 problem detail
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
