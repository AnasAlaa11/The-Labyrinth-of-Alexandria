package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
     * @throws IllegalArgumentException if an enemy stands on a cell enemies may not enter, or two enemies share a cell
     */
    public GameSession(String id, GameSetup setup, Maze maze, List<Enemy> enemies,
                       RandomSource random, Instant startedAt) {
        this.id = id;
        this.setup = setup;
        this.maze = maze;
        this.hero = new Hero(maze.entrance());
        this.enemies = List.copyOf(enemies);
        this.random = random;
        this.startedAt = startedAt;
        Set<Position> seen = new HashSet<>();
        for (Enemy e : this.enemies) {
            if (!maze.inBounds(e.position()) || !maze.typeAt(e.position()).isEnemyPassable()) {
                throw new IllegalArgumentException("enemy " + e.id() + " placed on a forbidden cell " + e.position());
            }
            if (!seen.add(e.position())) {
                throw new IllegalArgumentException("two enemies share the cell " + e.position());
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
        return ++turn;
    }

    /**
     * Ends the game with the given result. The first result wins: calling it again on a finished game does
     * nothing, so a WON can never be turned into a LOST afterwards. The end time is stamped separately by
     * {@link #markEnded(Instant)}, so the rules do not need a clock.
     *
     * @param result WON or LOST
     * @throws IllegalArgumentException if {@code result} is IN_PROGRESS
     */
    public void finish(GameStatus result) {
        if (result == GameStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("a game cannot finish as IN_PROGRESS");
        }
        if (!isFinished()) {
            this.status = result;
        }
    }

    /**
     * Records the moment the game ended. Ignored while the game is running or if already stamped.
     *
     * @param at the end time
     */
    public void markEnded(Instant at) {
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
     */
    public Score score(Instant now) {
        Instant end = endedAt != null ? endedAt : now;
        return new Score(hero.gemsCollected(), turn, hero.lives(), Duration.between(startedAt, end));
    }

    /**
     * Finds the gem on a cell.
     *
     * @param p the cell
     * @return the gem, or empty if there is none
     */
    public Optional<Gem> gemAt(Position p) {
        return gems.stream().filter(g -> g.position().equals(p)).findFirst();
    }

    /**
     * Removes the gem on a cell, if any.
     *
     * @param p the cell
     */
    public void removeGemAt(Position p) {
        gems.removeIf(g -> g.position().equals(p));
    }

    /**
     * Puts a gem on the board. The caller (the spawner) is responsible for the "free cell" and
     * "at most G gems" rules.
     *
     * @param g the gem
     */
    public void addGem(Gem g) {
        gems.add(g);
    }

    /**
     * Finds the enemy on a cell.
     *
     * @param p the cell
     * @return the enemy, or empty if no enemy stands there
     */
    public Optional<Enemy> enemyAt(Position p) {
        return enemies.stream().filter(e -> e.position().equals(p)).findFirst();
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
