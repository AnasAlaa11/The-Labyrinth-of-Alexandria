package com.alexu.cse223.labyrinth.support;

import com.alexu.cse223.labyrinth.domain.engine.CellEffectRegistry;
import com.alexu.cse223.labyrinth.domain.engine.CollisionResolver;
import com.alexu.cse223.labyrinth.domain.engine.GameEngine;
import com.alexu.cse223.labyrinth.domain.engine.GemSpawner;
import com.alexu.cse223.labyrinth.domain.events.SimpleEventBus;
import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.GameSetup;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

/** Test helper that wires a session, an event bus with a recording observer, and an engine. */
public final class Fixture {

    public static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");

    public final GameSession session;
    public final GameEngine engine;
    public final SimpleEventBus bus = new SimpleEventBus();
    public final RecordingObserver observer = new RecordingObserver();

    
    /** Engine without gem spawning. */
    public Fixture(Maze maze, RandomSource random, List<Enemy> enemies) {
        this(maze, random, enemies, (s, e) -> Optional.empty());
    }

    public Fixture(Maze maze, RandomSource random, List<Enemy> enemies, GemSpawner spawner) {
        this(maze, random, enemies, spawner,
                CellEffectRegistry.withDefaults(), GameConfig.DEFAULT);
    }

    /** Creates a fixture with custom cell effects. */
    public Fixture(Maze maze, RandomSource random, List<Enemy> enemies,
                   GemSpawner spawner, CellEffectRegistry effects) {
        this(maze, random, enemies, spawner, effects, GameConfig.DEFAULT);
    }

    /** Creates a fixture with a session-specific gem configuration. */
    public Fixture(Maze maze, RandomSource random, List<Enemy> enemies,
                   GemSpawner spawner, GameConfig config) {
        this(maze, random, enemies, spawner,
                CellEffectRegistry.withDefaults(), config);
    }

    /** Creates a fixture with custom cell effects and gem configuration. */
    public Fixture(Maze maze, RandomSource random, List<Enemy> enemies,
                   GemSpawner spawner, CellEffectRegistry effects,
                   GameConfig config) {

        this.session = new GameSession(
                "g1",
                new GameSetup("omar", "test", "easy", 1L),
                maze,
                enemies,
                random,
                T0,
                config
        );

        bus.subscribe(observer);

        this.engine = new GameEngine(
                effects,
                spawner,
                new CollisionResolver(),
                bus,
                Clock.fixed(T0.plusSeconds(90), ZoneOffset.UTC)
        );
    }
}
