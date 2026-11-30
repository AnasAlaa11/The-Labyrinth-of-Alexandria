package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Position;

/**
 * The hero made an accepted step. Later events of the same turn (teleport, life lost) say what happened next.
 *
 * @param gameId the game
 * @param turn   the turn number
 * @param from   the cell the hero left
 * @param to     the cell the hero stepped onto
 */
public record HeroMoved(String gameId, int turn, Position from, Position to) implements DomainEvent {
}
