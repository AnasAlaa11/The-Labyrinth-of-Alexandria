package com.alexu.cse223.labyrinth.infrastructure;

import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.port.GameRepository;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public final class InMemoryGameRepository implements GameRepository {

    private final ConcurrentHashMap<String, GameSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void save(GameSession session) {
        Objects.requireNonNull(session, "session");
        GameSession existing = sessions.putIfAbsent(session.id(), session);
        if (existing != null) {
            throw new IllegalStateException("a game with id '" + session.id() + "' already exists");
        }
    }

    @Override
    public Optional<GameSession> findById(String id) {
        return Optional.ofNullable(id == null ? null : sessions.get(id));
    }

    @Override
    public boolean replace(GameSession session) {
        Objects.requireNonNull(session, "session");
        return sessions.replace(session.id(), session) != null;
    }

    @Override
    public Optional<GameSession> deleteById(String id) {
        return Optional.ofNullable(id == null ? null : sessions.remove(id));
    }
}
