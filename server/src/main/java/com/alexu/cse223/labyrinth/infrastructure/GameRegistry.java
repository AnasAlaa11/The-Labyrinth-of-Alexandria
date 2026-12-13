package com.alexu.cse223.labyrinth.infrastructure;

import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import com.alexu.cse223.labyrinth.domain.creation.MazeValidator;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.port.GameRepository;
import com.alexu.cse223.labyrinth.domain.port.MazeSource;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

/**
 * Process-wide game data store. Its explicit singleton construction is independent of Spring's bean scope.
 *
 * <p>The concurrent map makes individual repository operations (including ID collision checks) atomic.
 * It does not serialize mutations performed on a mutable {@link GameSession} after it has been retrieved.
 * Same-game request serialization therefore belongs at the application/facade operation boundary and is
 * not claimed by this repository.</p>
 */
public final class GameRegistry implements GameRepository {

    private static final int SHIPPED_MAZE_COUNT = 10;

    private static volatile GameRegistry instance;

    private final MazeCatalogue mazeCatalogue;
    private final ConcurrentHashMap<String, GameSession> sessions = new ConcurrentHashMap<>();

    private GameRegistry() {
        mazeCatalogue = new MazeCatalogue(
                shippedMazeSources(),
                new MazeValidator());
    }

    /** The ten shipped JSON mazes, maze-01 through maze-10, in numeric order. */
    private static List<MazeSource> shippedMazeSources() {
        return IntStream.rangeClosed(1, SHIPPED_MAZE_COUNT)
                .mapToObj(n -> (MazeSource) new JsonMazeAdapter(String.format("mazes/maze-%02d.json", n)))
                .toList();
    }

    /** Returns the safely initialized process-wide registry instance. */
    public static GameRegistry getInstance() {
        GameRegistry current = instance;
        if (current == null) {
            synchronized (GameRegistry.class) {
                current = instance;
                if (current == null) {
                    current = new GameRegistry();
                    instance = current;
                }
            }
        }
        return current;
    }

    /** Returns the immutable catalogue owned by this registry. */
    public MazeCatalogue mazeCatalogue() {
        return mazeCatalogue;
    }

    /** {@inheritDoc} */
    @Override
    public void save(GameSession session) {
        Objects.requireNonNull(session, "session");
        GameSession existing = sessions.putIfAbsent(session.id(), session);
        if (existing != null) {
            throw new IllegalStateException("a game with id '" + session.id() + "' already exists");
        }
    }

    /** {@inheritDoc} */
    @Override
    public Optional<GameSession> findById(String id) {
        return Optional.ofNullable(id == null ? null : sessions.get(id));
    }

    /** {@inheritDoc} */
    @Override
    public boolean replace(GameSession session) {
        Objects.requireNonNull(session, "session");
        return sessions.replace(session.id(), session) != null;
    }

    /** {@inheritDoc} */
    @Override
    public Optional<GameSession> deleteById(String id) {
        return Optional.ofNullable(id == null ? null : sessions.remove(id));
    }
}
