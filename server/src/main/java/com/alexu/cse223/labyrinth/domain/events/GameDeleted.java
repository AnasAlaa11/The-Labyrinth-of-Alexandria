package com.alexu.cse223.labyrinth.domain.events;

/**
 * A game was removed. Projections (HUD, event log) listen for it to drop what they remember about the game.
 * <p>
 * Contract only. Deletion is not part of a turn, so {@code GameEngine} never publishes this event. The project
 * has no game-deletion flow yet (the facade/session-management package is empty), so nothing publishes it in
 * production today. Whichever session-management component later removes a session from the registry must
 * publish it, passing the turn the game had reached (design decision D-32).
 *
 * @param gameId the game that was deleted
 * @param turn   number of accepted moves when it was deleted
 */
public record GameDeleted(String gameId, int turn) implements DomainEvent {
}
