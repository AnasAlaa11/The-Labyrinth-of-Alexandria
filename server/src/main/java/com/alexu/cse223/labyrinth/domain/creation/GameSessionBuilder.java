package com.alexu.cse223.labyrinth.domain.creation;

import com.alexu.cse223.labyrinth.domain.model.*;
import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import com.alexu.cse223.labyrinth.domain.port.RandomSourceFactory;
import com.alexu.cse223.labyrinth.domain.port.SeedProvider;
import com.alexu.cse223.labyrinth.domain.strategy.LevelDefinition;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Builds one fully initialized {@link GameSession} from the choices for a new game.
 *
 * <p>This class is deliberately not a Spring component: it contains mutable, request-specific
 * builder state and must be obtained from a supplier (or equivalent factory) for every game
 * creation. A successful {@link #build()} consumes the Builder; setters and later build attempts
 * are rejected, so one instance cannot accidentally assemble multiple sessions. The injected
 * collaborators are stateless/shared services; the {@link RandomSource} created during
 * {@link #build()} belongs exclusively to the resulting session.</p>
 *
 * <p>The validated {@link GameConfig} is copied into the resulting session. This keeps the gem
 * spawning rules attached to the game that requested them, so concurrent sessions may use different
 * probabilities and maximum gem counts without sharing mutable or request-specific state.</p>
 */
public final class GameSessionBuilder {

    private final Clock clock;
    private final SeedProvider seedProvider;
    private final RandomSourceFactory randomFactory;

    private String id;
    private String playerName;
    private Maze maze;
    private LevelDefinition level;
    private Long seed;
    private GameConfig config;
    private boolean built;

    /**
     * Creates a builder with the shared infrastructure collaborators.
     *
     * @param clock source of the session start instant
     * @param seedProvider resolves a seed only when the request did not supply one
     * @param randomFactory creates the independent random stream owned by the session
     * @throws NullPointerException if any collaborator is {@code null}
     */
    public GameSessionBuilder(Clock clock, SeedProvider seedProvider, RandomSourceFactory randomFactory) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.seedProvider = Objects.requireNonNull(seedProvider, "seedProvider");
        this.randomFactory = Objects.requireNonNull(randomFactory, "randomFactory");
    }

    /**
     * Sets the game identifier.
     *
     * @param id non-blank game identifier
     * @return this builder
     * @throws IllegalStateException if this Builder has already built a session
     */
    public GameSessionBuilder withId(String id) {
        ensureNotBuilt();
        this.id = id;
        return this;
    }

    /**
     * Sets the player's display name.
     *
     * @param playerName non-blank player name
     * @return this builder
     * @throws IllegalStateException if this Builder has already built a session
     */
    public GameSessionBuilder withPlayerName(String playerName) {
        ensureNotBuilt();
        this.playerName = playerName;
        return this;
    }

    /**
     * Sets the immutable maze selected for the game.
     *
     * @param maze selected maze
     * @return this builder
     * @throws IllegalStateException if this Builder has already built a session
     */
    public GameSessionBuilder withMaze(Maze maze) {
        ensureNotBuilt();
        this.maze = maze;
        return this;
    }

    /**
     * Sets the level creator used to select enemy count and create each enemy's movement Strategy.
     *
     * @param level selected level definition
     * @return this builder
     * @throws IllegalStateException if this Builder has already built a session
     */
    public GameSessionBuilder withLevel(LevelDefinition level) {
        ensureNotBuilt();
        this.level = level;
        return this;
    }

    /**
     * Sets an optional, caller-supplied seed. Passing {@code null} requests seed resolution through
     * {@link SeedProvider} during {@link #build()}.
     *
     * @param seed optional seed; {@code null} means omitted
     * @return this builder
     * @throws IllegalStateException if this Builder has already built a session
     */
    public GameSessionBuilder withSeed(Long seed) {
        ensureNotBuilt();
        this.seed = seed;
        return this;
    }

    /**
     * Sets the validated game configuration required by the start-game contract.
     *
     * @param config gem-spawning configuration
     * @return this builder
     * @throws IllegalStateException if this Builder has already built a session
     */
    public GameSessionBuilder withConfig(GameConfig config) {
        ensureNotBuilt();
        this.config = config;
        return this;
    }

    /**
     * Validates the request and constructs an independent game aggregate.
     *
     * <p>The supplied seed is retained unchanged. An omitted seed is resolved exactly once. Exactly
     * one {@code RandomSource} is created from that resolved seed and is used both for initial enemy
     * placement and later session decisions. Enemy candidates are enumerated in row-major order;
     * selected positions are removed before the next enemy is placed. Enemy IDs are one-based and
     * assigned in creation order.</p>
     *
     * <p>The current {@link GameSession} constructor creates the Hero at the maze Entrance with
     * three lives, an empty gem collection, status {@code IN_PROGRESS}, turn {@code 0}, and no end
     * timestamp. The builder intentionally reuses those existing aggregate guarantees.</p>
     *
     * @return the fully initialized session
     * @throws IllegalStateException if this Builder has already successfully built a session, or
     *                                the maze has fewer eligible cells than the level requires
     * @throws NullPointerException if a required request value or a factory result is {@code null}
     * @throws IllegalArgumentException if an identifier or player name is blank, or the level's
     *                                  configured enemy count is invalid
     */
    public GameSession build() {
        ensureNotBuilt();
        int enemyCount = validateRequest();

        long actualSeed = seed != null ? seed : seedProvider.nextSeed();
        RandomSource sessionRandom = Objects.requireNonNull(
                randomFactory.create(actualSeed), "randomFactory returned null");
        GameSetup setup = new GameSetup(playerName, maze.id(), level.id(), actualSeed);
        List<Enemy> enemies = placeEnemies(sessionRandom, enemyCount);

        GameSession session = new GameSession(
                id, setup, maze, enemies, sessionRandom, clock.instant(), config);
        built = true;
        return session;
    }

    private int validateRequest() {
        requireText(id, "id");
        requireText(playerName, "playerName");
        Objects.requireNonNull(maze, "maze");
        Objects.requireNonNull(level, "level");
        // A session must retain its own immutable rules configuration; this is not merely a
        // composition-root validation value.
        Objects.requireNonNull(config, "config");
        requireText(maze.id(), "maze.id");
        requireText(level.id(), "level.id");
        int enemyCount = level.enemyCount();
        if (enemyCount < 2) {
            throw new IllegalArgumentException("level enemyCount must be at least 2: " + enemyCount);
        }
        return enemyCount;
    }

    /**
     * Places the level's configured number of enemies using the session random stream.
     *
     * <p>Enemy candidates use {@code CellType.isEnemyPassable()}, matching the specification:
     * enemies may enter FLOOR, ENTRANCE, and EXIT, but never WALL, WELL, or LOOPHOLE. The Entrance
     * itself is excluded from initial placement because the Hero starts there. EXIT cells remain
     * valid enemy destinations. The stable enumeration order is row-major (top-to-bottom, then
     * left-to-right).</p>
     *
     * @param random the one random source that will be owned by the new session
     * @return enemies in stable ID / creation order
     * @throws IllegalStateException if there are not enough eligible cells
     */
    private List<Enemy> placeEnemies(RandomSource random, int required) {
        List<Position> candidates = new ArrayList<>();
        Position entrance = maze.entrance();
        for (int y = 0; y < maze.height(); y++) {
            for (int x = 0; x < maze.width(); x++) {
                Position candidate = new Position(x, y);
                if (!candidate.equals(entrance) && maze.typeAt(candidate).isEnemyPassable()) {
                    candidates.add(candidate);
                }
            }
        }

        if (candidates.size() < required) {
            throw new IllegalStateException("level '" + level.id() + "' requires " + required
                    + " enemies, but maze '" + maze.id() + "' has only " + candidates.size()
                    + " eligible enemy cells");
        }

        List<Enemy> enemies = new ArrayList<>(required);
        for (int index = 0; index < required; index++) {
            int candidateIndex = random.nextInt(candidates.size());
            Position chosen = candidates.remove(candidateIndex);
            var strategy = Objects.requireNonNull(level.createStrategy(),
                    "level.createStrategy() returned null for enemy " + (index + 1));
            enemies.add(new Enemy(index + 1, chosen, strategy));
        }
        return List.copyOf(enemies);
    }

    private void ensureNotBuilt() {
        if (built) {
            throw new IllegalStateException("this GameSessionBuilder has already built a session; obtain a fresh builder");
        }
    }

    private static void requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
