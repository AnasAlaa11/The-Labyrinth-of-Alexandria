package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.events.GemSpawned;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Position;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Spawns a gem using the immutable {@link GameConfig} owned by
 * the current session. This lets simultaneous sessions use different rules while sharing one stateless
 * spawner. Random draws are fixed so replays stay identical: exactly one {@code nextDouble()} per call,
 * plus one {@code nextInt(freeCells)} only when a gem is really placed.
 */
public final class ProbabilisticGemSpawner implements GemSpawner {

    private final GameConfig configuredConfig;

    /** Creates a stateless spawner; all tuning parameters are read from the supplied session. */
    public ProbabilisticGemSpawner() {
        this.configuredConfig = null;
    }

    /**
     * Creates a spawner with a fixed configuration for legacy callers.
     *
     * <p>New callers should use the no-argument constructor so each session supplies its own
     * configuration.</p>
     *
     * @param config fixed gem-spawning rules
     * @throws NullPointerException if {@code config} is {@code null}
     */
    public ProbabilisticGemSpawner(GameConfig config) {
        this.configuredConfig = Objects.requireNonNull(config, "config");
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Gem> trySpawn(GameSession session, List<DomainEvent> events) {
        GameConfig config = configuredConfig != null ? configuredConfig : session.config();
        double roll = session.random().nextDouble();
        if (roll >= config.gemProbability() || session.gems().size() >= config.maxGems()) {
            return Optional.empty();
        }
        List<Position> free = session.freeFloorCells();
        if (free.isEmpty()) {
            return Optional.empty();
        }
        Position at = free.get(session.random().nextInt(free.size()));
        Gem gem = new Gem(at);
        session.addGem(gem);
        events.add(new GemSpawned(session.id(), session.turn(), at));
        return Optional.of(gem);
    }
}
