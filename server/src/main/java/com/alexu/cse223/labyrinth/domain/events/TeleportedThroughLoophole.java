package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Position;

/**
 * The hero stepped on a loophole and was moved to its partner. No life was lost.
 *
 * @param gameId the game
 * @param turn   the turn number
 * @param from   the loophole the hero entered
 * @param to     the partner loophole where the hero now stands
 */
public record TeleportedThroughLoophole(String gameId, int turn, Position from, Position to)
        implements DomainEvent {
}
