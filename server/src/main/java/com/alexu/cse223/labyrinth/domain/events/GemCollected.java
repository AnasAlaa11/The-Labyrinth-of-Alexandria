package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Position;

/**
 * The hero picked up a gem.
 *
 * @param gameId         the game
 * @param turn           the turn number
 * @param at             the cell of the gem
 * @param livesRemaining lives after the pick-up (unchanged if the hero was at the cap)
 * @param gemsCollected  total gems collected so far
 */
public record GemCollected(String gameId, int turn, Position at, int livesRemaining, int gemsCollected)
        implements DomainEvent {
}
