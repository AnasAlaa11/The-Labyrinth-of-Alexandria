package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Position;

/**
 * A new gem appeared on the board at the end of a turn.
 *
 * @param gameId the game
 * @param turn   the turn number
 * @param at     the cell where it appeared
 */
public record GemSpawned(String gameId, int turn, Position at) implements DomainEvent {
}
