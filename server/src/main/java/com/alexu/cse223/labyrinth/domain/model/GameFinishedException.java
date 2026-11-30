package com.alexu.cse223.labyrinth.domain.model;

/** Thrown when a move is attempted on a game that is already WON or LOST. */
public class GameFinishedException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param gameId id of the finished game
     * @param status the terminal status (WON or LOST)
     */
    public GameFinishedException(String gameId, GameStatus status) {
        super("game " + gameId + " is already finished: " + status);
    }
}
