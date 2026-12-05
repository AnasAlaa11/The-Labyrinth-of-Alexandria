package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import java.util.List;

/**
 * What one accepted turn produced.
 *
 * @param events the events of the turn, in the order they happened (GameEnded last, if the game ended)
 * @param status the game status after the turn
 */
public record TurnResult(List<DomainEvent> events, GameStatus status) {

    /** Copies the event list so a result cannot be changed after the turn. */
    public TurnResult {
        events = List.copyOf(events);
    }
}
