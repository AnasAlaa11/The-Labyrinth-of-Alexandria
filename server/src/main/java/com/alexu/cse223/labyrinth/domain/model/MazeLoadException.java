package com.alexu.cse223.labyrinth.domain.model;

/**
 * Thrown when a maze cannot be loaded into the catalogue: the file is missing or unreadable, its format is
 * wrong, two mazes share an id, or the maze breaks a maze rule. The message always says which source failed.
 */
public class MazeLoadException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message what went wrong, written for a human reader
     */
    public MazeLoadException(String message) {
        super(message);
    }

    /**
     * Creates the exception with the original cause.
     *
     * @param message what went wrong, written for a human reader
     * @param cause   the underlying exception (I/O error, parse error, invalid maze...)
     */
    public MazeLoadException(String message, Throwable cause) {
        super(message, cause);
    }
}
