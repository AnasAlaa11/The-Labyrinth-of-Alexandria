package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Aggregate root: one play-through. It owns the mutable state of a game (hero, enemies, gems, status, turn
 * counter, random source) and guards its invariants. It contains NO turn logic: that belongs to the engine.
 */
public final class GameSession {

    private final String id;
    private final GameSetup setup;
    private final Maze maze;
    private final GameConfig config;
    private final Hero hero;
    private final List<Enemy> enemies;
    private final List<Gem> gems = new ArrayList<>();
    private final RandomSource random;
    private final Instant startedAt;
    private GameStatus status = GameStatus.IN_PROGRESS;
    private int turn;
    private Instant endedAt;

    /**
     * Creates a game with the hero on the maze entrance, 3 lives, no gems and turn 0.
     *
     * @param id        unique id of the game
     * @param setup     the player's choices
     * @param maze      the (shared, immutable) maze
     * @param enemies   the enemies, in update order
     * @param random    the random source for this game (already seeded)
     * @param startedAt when the game started
     * @throws NullPointerException if a required argument is {@code null}
     * @throws IllegalArgumentException if the id is blank, an enemy starts on the Entrance or a forbidden
     *                                   cell, or two enemies share a cell
     */
    public GameSession(String id, GameSetup setup, Maze maze, List<Enemy> enemies,
                       RandomSource random, Instant startedAt) {
        this(id, setup, maze, enemies, random, startedAt, GameConfig.DEFAULT);
    }

    /**
     * Creates a game with its own immutable rules configuration.
     *
     * @param id        unique id of the game
     * @param setup     the player's choices
     * @param maze      the (shared, immutable) maze
     * @param enemies   the enemies, in update order
     * @param random    the random source for this game (already seeded)
     * @param startedAt when the game started
     * @param config    this session's gem-spawning probability and maximum gem count
     * @throws NullPointerException if a required argument is {@code null}
     * @throws IllegalArgumentException if the id is blank, an enemy starts on the Entrance or a forbidden
     *                                  cell, or two enemies share a cell
     */
    public GameSession(String id, GameSetup setup, Maze maze, List<Enemy> enemies,
                       RandomSource random, Instant startedAt, GameConfig config) {
        this.id = requireText(id, "id");
        this.setup = Objects.requireNonNull(setup, "setup");
        this.maze = Objects.requireNonNull(maze, "maze");
        this.config = Objects.requireNonNull(config, "config");
        this.hero = new Hero(maze.entrance());
        this.enemies = List.copyOf(Objects.requireNonNull(enemies, "enemies"));
        this.random = Objects.requireNonNull(random, "random");
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt");
        Set<Position> seenPositions = new HashSet<>();
        for (Enemy e : this.enemies) {
            Position enemyPosition = e.position();
            if (!maze.inBounds(enemyPosition)
                    || !maze.typeAt(enemyPosition).isEnemyPassable()
                    || enemyPosition.equals(maze.entrance())) {
                throw new IllegalArgumentException("enemy " + e.id() + " placed on a forbidden or occupied cell "
                        + enemyPosition);
            }
            if (!seenPositions.add(enemyPosition)) {
                throw new IllegalArgumentException("two enemies share the cell " + enemyPosition);
            }
        }
    }

    /**
     * Game id.
     *
     * @return the id
     */
    public String id() {
        return id;
    }

    /**
     * The player's choices (name, maze, level, seed).
     *
     * @return the setup
     */
    public GameSetup setup() {
        return setup;
    }

    /**
     * The maze being played.
     *
     * @return the immutable maze
     */
    public Maze maze() {
        return maze;
    }

    /**
     * The immutable rules configuration used by this session's gem spawner.
     *
     * @return the probability and maximum gem count selected when the session was built
     */
    public GameConfig config() {
        return config;
    }

    /**
     * The hero.
     *
     * @return the mutable hero object of this game
     */
    public Hero hero() {
        return hero;
    }

    /**
     * The enemies in update order.
     *
     * @return an unmodifiable list; the enemies themselves are mutable
     */
    public List<Enemy> enemies() {
        return enemies;
    }

    /**
     * Gems currently on the board.
     *
     * @return a snapshot copy; changing it does not change the game
     */
    public List<Gem> gems() {
        return List.copyOf(gems);
    }

    /**
     * Current status.
     *
     * @return IN_PROGRESS, WON or LOST
     */
    public GameStatus status() {
        return status;
    }

    /**
     * Number of accepted moves so far.
     *
     * @return the turn counter, 0 for a new game
     */
    public int turn() {
        return turn;
    }

    /**
     * The random source of this game. Every random decision (enemy wandering, gem spawning) draws from it.
     *
     * @return the random source
     */
    public RandomSource random() {
        return random;
    }

    /**
     * Whether the game has ended.
     *
     * @return {@code true} if the status is WON or LOST
     */
    public boolean isFinished() {
        return status != GameStatus.IN_PROGRESS;
    }

    /**
     * Counts one accepted move.
     *
     * @return the new turn number (1 for the first move)
     */
    public int incrementTurn() {
        if (isFinished()) {
            throw new IllegalStateException("a finished game cannot advance its turn");
        }
        turn = Math.incrementExact(turn);
        return turn;
    }

    /**
     * Ends the game with the given result. The first result wins: calling it again on a finished game does
     * nothing, so a WON can never be turned into a LOST afterwards. The end time is stamped separately by
     * {@link #markEnded(Instant)}, so the rules do not need a clock.
     *
     * @param result WON or LOST
     * @throws NullPointerException if {@code result} is {@code null}
     * @throws IllegalArgumentException if {@code result} is IN_PROGRESS
     */
    public void finish(GameStatus result) {
        Objects.requireNonNull(result, "result");
        if (result == GameStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("a game cannot finish as IN_PROGRESS");
        }
        if (!isFinished()) {
            this.status = result;
        }
    }

    /**
     * Finishes the game and records its end time in one aggregate operation. If the game has already finished,
     * the first terminal result and the first recorded end time are preserved.
     *
     * @param result terminal result, either {@link GameStatus#WON} or {@link GameStatus#LOST}
     * @param at instant at which the game finished
     * @throws NullPointerException if {@code result} or {@code at} is {@code null}
     * @throws IllegalArgumentException if {@code result} is {@link GameStatus#IN_PROGRESS}
     */
    public void finish(GameStatus result, Instant at) {
        Objects.requireNonNull(at, "at");
        finish(result);
        markEnded(at);
    }

    /**
     * Records the moment the game ended. Ignored while the game is running or if already stamped.
     *
     * @param at the end time
     * @throws NullPointerException if {@code at} is {@code null}
     */
    public void markEnded(Instant at) {
        Objects.requireNonNull(at, "at");
        if (isFinished() && endedAt == null) {
            this.endedAt = at;
        }
    }

    /**
     * End time of the game.
     *
     * @return the end time, or empty while the game is running
     */
    public Optional<Instant> endedAt() {
        return Optional.ofNullable(endedAt);
    }

    /**
     * Start time of the game.
     *
     * @return the start time
     */
    public Instant startedAt() {
        return startedAt;
    }

    /**
     * Builds the score of this game.
     *
     * @param now used as the end of the time span if the game is still running
     * @return gems collected, turns, lives remaining and elapsed time
     * @throws NullPointerException if {@code now} is {@code null}
     */
    public Score score(Instant now) {
        Objects.requireNonNull(now, "now");
        Instant end = endedAt != null ? endedAt : now;
        return new Score(hero.gemsCollected(), turn, hero.lives(), Duration.between(startedAt, end));
    }

    /**
     * Returns the final score using only the timestamps already recorded by this session.
     *
     * @return the final score after the game has ended
     * @throws IllegalStateException if the game is still running or its end time has not yet been recorded
     */
    public Score score() {
        if (!isFinished() || endedAt == null) {
            throw new IllegalStateException("a final score requires a finished game with a recorded end time");
        }
        return score(endedAt);
    }

    /**
     * Finds the gem on a cell.
     *
     * @param p the cell
     * @return the gem, or empty if there is none
     * @throws NullPointerException if {@code p} is {@code null}
     */
    public Optional<Gem> gemAt(Position p) {
        Objects.requireNonNull(p, "p");
        return gems.stream().filter(g -> g.position().equals(p)).findFirst();
    }

    /**
     * Removes the gem on a cell, if any.
     *
     * @param p the cell
     * @throws NullPointerException if {@code p} is {@code null}
     */
    public void removeGemAt(Position p) {
        Objects.requireNonNull(p, "p");
        gems.removeIf(g -> g.position().equals(p));
    }

    /**
     * Puts a gem on an in-bounds FLOOR cell. The caller (normally the spawner) is responsible for selecting
     * an unoccupied position from {@link #freeFloorCells()} and for the configured "at most G gems" limit;
     * this aggregate enforces cell type and gem-position uniqueness. Actor overlap is not rejected here so
     * restored / explicitly prepared states can still exercise collision-before-pickup behavior.
     *
     * @param g the gem
     * @throws NullPointerException if {@code g} is {@code null}
     * @throws IllegalArgumentException if its cell is outside the maze, is not FLOOR, or a gem is already there
     */
    public void addGem(Gem g) {
        Objects.requireNonNull(g, "g");
        Position p = g.position();
        if (!maze.inBounds(p) || maze.typeAt(p) != CellType.FLOOR) {
            throw new IllegalArgumentException("a gem must be placed on a FLOOR cell: " + p);
        }
        if (gemAt(p).isPresent()) {
            throw new IllegalArgumentException("a gem already exists at: " + p);
        }
        gems.add(g);
    }

    /**
     * Finds the enemy on a cell.
     *
     * @param p the cell
     * @return the enemy, or empty if no enemy stands there
     * @throws NullPointerException if {@code p} is {@code null}
     */
    public Optional<Enemy> enemyAt(Position p) {
        Objects.requireNonNull(p, "p");
        return enemies.stream().filter(e -> e.position().equals(p)).findFirst();
    }

    /**
     * Builds a movement snapshot for an enemy belonging to this session. The occupied set contains the
     * positions of every other enemy, but never the current enemy itself.
     *
     * @param enemy an enemy instance owned by this session
     * @return the current movement facts, including this session's random source
     * @throws IllegalArgumentException if {@code enemy} is not one of this session's enemy instances
     * @throws IllegalStateException if an enemy's current position is invalid or two enemies now overlap
     */
    public MovementContext contextFor(Enemy enemy) {
        if (enemy == null || !enemies.contains(enemy)) {
            throw new IllegalArgumentException("enemy does not belong to this session");
        }
        Position self = enemy.position();
        if (!maze.inBounds(self) || !maze.typeAt(self).isEnemyPassable()) {
            throw new IllegalStateException("enemy " + enemy.id() + " is not on a legal enemy cell: " + self);
        }
        Set<Position> occupied = new LinkedHashSet<>();
        for (Enemy other : enemies) {
            if (other == enemy) {
                continue;
            }
            Position otherPosition = other.position();
            if (!maze.inBounds(otherPosition) || !maze.typeAt(otherPosition).isEnemyPassable()) {
                throw new IllegalStateException("enemy " + other.id()
                        + " is not on a legal enemy cell: " + otherPosition);
            }
            if (otherPosition.equals(self) || !occupied.add(otherPosition)) {
                throw new IllegalStateException("multiple enemies occupy: " + otherPosition);
            }
        }
        return new MovementContext(self, hero.position(), maze, occupied, random);
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }

    /**
     * Cells where a gem may appear: FLOOR cells with no hero, no enemy and no gem (decision D-23).
     *
     * @return the positions in row-major order (top row first), so that "the i-th free cell" is reproducible
     */
    public List<Position> freeFloorCells() {
        List<Position> free = new ArrayList<>();
        for (int y = 0; y < maze.height(); y++) {
            for (int x = 0; x < maze.width(); x++) {
                Position p = new Position(x, y);
                if (maze.typeAt(p) == CellType.FLOOR
                        && !p.equals(hero.position())
                        && enemyAt(p).isEmpty()
                        && gemAt(p).isEmpty()) {
                    free.add(p);
                }
            }
        }
        return free;
    }
}
