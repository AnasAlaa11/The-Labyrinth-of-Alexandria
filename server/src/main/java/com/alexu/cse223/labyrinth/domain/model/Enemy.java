package com.alexu.cse223.labyrinth.domain.model;

import java.util.Objects;

/**
 * A guardian. It knows only its id, its cell and its strategy; all "how to move" logic lives in the
 * strategy, so this class never changes when a new level is invented.
 */
public final class Enemy {

    private final int id;
    private Position position;
    private EnemyMovementStrategy strategy;

    /**
     * Creates an enemy.
     *
     * @param id       number that fixes the update order (lower ids move first)
     * @param position starting cell
     * @param strategy movement behaviour
     */
    public Enemy(int id, Position position, EnemyMovementStrategy strategy) {
        this.id = id;
        this.position = Objects.requireNonNull(position, "position");
        this.strategy = Objects.requireNonNull(strategy, "strategy");
    }

    /**
     * Identity and update order of this enemy.
     *
     * @return the id
     */
    public int id() {
        return id;
    }

    /**
     * Current cell.
     *
     * @return the position
     */
    public Position position() {
        return position;
    }

    /**
     * Asks the strategy for the next cell. Nothing is moved here.
     *
     * @param ctx the situation as seen by this enemy
     * @return the strategy's answer (see {@link EnemyMovementStrategy#nextPosition})
     */
    public Position chooseNext(MovementContext ctx) {
        return strategy.nextPosition(ctx);
    }

    /**
     * Moves the enemy. The engine has already checked that the cell is legal.
     *
     * @param p the new cell
     */
    public void moveTo(Position p) {
        this.position = Objects.requireNonNull(p, "p");
    }

    /**
     * Replaces the movement behaviour at run time.
     *
     * @param s the new strategy, must not be {@code null}
     */
    public void changeStrategy(EnemyMovementStrategy s) {
        this.strategy = Objects.requireNonNull(s, "s");
    }
}
