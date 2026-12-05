package com.alexu.cse223.labyrinth.domain.events;

/**
 * A game was removed. Projections (HUD, event log) listen for it to drop what they remember about the game.
 * <p>
 * Contract only: deletion is not part of the turn, so the engine never publishes this event. The facade that
 * removes the session from the repository publishes it (UML sequence S11, decision D-32), passing the turn the
 * game had reached.
 *
 * @param gameId the game that was deleted
 * @param turn   number of accepted moves when it was deleted
 */
public record GameDeleted(String gameId, int turn) implements DomainEvent {
}
