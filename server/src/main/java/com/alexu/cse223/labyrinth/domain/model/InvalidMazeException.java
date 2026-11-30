package com.alexu.cse223.labyrinth.domain.model;

/** Thrown when a maze definition breaks one of the maze rules (size, entrance, exits, loopholes, reachability). */
public class InvalidMazeException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message the rule that was broken, written for a human reader
     */
    public InvalidMazeException(String message) {
        super(message);
    }
}
