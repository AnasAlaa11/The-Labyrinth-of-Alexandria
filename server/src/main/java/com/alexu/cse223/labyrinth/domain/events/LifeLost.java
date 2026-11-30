package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Position;

/**
 * The hero lost one life and was sent back to the entrance.
 *
 * @param gameId         the game
 * @param turn           the turn number
 * @param cause          {@link #WELL} or {@link #ENEMY_CONTACT}
 * @param livesRemaining lives left after the loss (0 means the game is lost)
 * @param respawn        the cell the hero was returned to
 */
public record LifeLost(String gameId, int turn, String cause, int livesRemaining, Position respawn)
        implements DomainEvent {

    /** Cause: the hero stepped into a well. */
    public static final String WELL = "WELL";
    /** Cause: the hero and an enemy met on the same cell. */
    public static final String ENEMY_CONTACT = "ENEMY_CONTACT";
}
