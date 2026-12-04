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
 * Spawns a gem with probability p per turn on a random free FLOOR cell, never exceeding G gems.
 * Random draws are fixed so replays stay identical: exactly one {@code nextDouble()} per call, plus one
 * {@code nextInt(freeCells)} only when a gem is really placed.
 */
public final class ProbabilisticGemSpawner implements GemSpawner {

    private final GameConfig config;

    /**
     * Creates the spawner.
     *
     * @param config probability p and maximum gem count G
     */
    public ProbabilisticGemSpawner(GameConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public Optional<Gem> trySpawn(GameSession session, List<DomainEvent> events) {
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
