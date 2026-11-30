package com.alexu.cse223.labyrinth.domain.model;

/**
 * Thrown when the hero is asked to move into a wall or off the grid. The game state is left
 * untouched: no turn is consumed and no random number is drawn.
 */
public class IllegalMoveException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message why the move is illegal
     */
    public IllegalMoveException(String message) {
        super(message);
    }
}
