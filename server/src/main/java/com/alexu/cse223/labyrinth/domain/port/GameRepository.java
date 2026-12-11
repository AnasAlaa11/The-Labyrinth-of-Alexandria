package com.alexu.cse223.labyrinth.domain.port;

import com.alexu.cse223.labyrinth.domain.model.GameSession;
import java.util.Optional;

/** Stores live game sessions behind a domain-owned persistence boundary. */
public interface GameRepository {

    /**
     * Stores a newly created session under its identifier.
     * @param session session to store
     * @throws IllegalStateException if the identifier is already present
     */
    void save(GameSession session);

    /**
     * Looks up a session without exposing storage details to the facade.
     * @param id session identifier
     * @return stored session, or empty when no session has that id
     */
    Optional<GameSession> findById(String id);

    /**
     * Replaces an existing session, as used when restarting a game.
     * @param session replacement session with the existing identifier
     * @return true when a prior session was replaced; false when the id was absent
     */
    boolean replace(GameSession session);

    /**
     * Removes a session by id.
     * @param id session identifier
     * @return removed session, or empty when no session had that id
     */
    Optional<GameSession> deleteById(String id);
}
