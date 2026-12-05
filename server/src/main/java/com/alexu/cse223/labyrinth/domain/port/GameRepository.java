package com.alexu.cse223.labyrinth.domain.port;

import com.alexu.cse223.labyrinth.domain.model.GameSession;
import java.util.Optional;

public interface GameRepository {

    void save(GameSession session);

    Optional<GameSession> findById(String id);

    boolean replace(GameSession session);

    Optional<GameSession> deleteById(String id);
}
