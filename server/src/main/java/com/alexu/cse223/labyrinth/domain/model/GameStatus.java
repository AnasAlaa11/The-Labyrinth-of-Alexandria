package com.alexu.cse223.labyrinth.domain.model;

/** Life-cycle state of a game session. WON and LOST are terminal: no further moves are accepted. */
public enum GameStatus {
    /** The hero is alive and has not reached an exit. */
    IN_PROGRESS,
    /** The hero stepped onto an EXIT. */
    WON,
    /** The hero ran out of lives. */
    LOST
}
