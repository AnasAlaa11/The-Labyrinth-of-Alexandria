package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import java.util.List;
import java.util.Optional;

/** The rule that decides whether and where a gem appears at the end of a turn. */
public interface GemSpawner {

    /**
     * Gives the world a chance to spawn a gem. If it does, the gem is added to the session and a GemSpawned
     * event is appended.
     *
     * @param session the game
     * @param events  list to which the event is appended
     * @return the new gem, or empty if nothing appeared
     */
    Optional<Gem> trySpawn(GameSession session, List<DomainEvent> events);
}
