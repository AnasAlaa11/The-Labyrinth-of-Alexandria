package com.alexu.cse223.labyrinth.domain.model;

/**
 * Strategy pattern: how one enemy chooses its next cell. Easy, Medium and Hard are three implementations;
 * adding a level means adding a class, not editing {@link Enemy} or the engine.
 */
public interface EnemyMovementStrategy {

    /**
     * Chooses where the enemy goes this turn.
     *
     * @param ctx what the enemy can see: its own cell, the hero, the maze, the cells taken by other enemies
     *            and the random source (the only allowed source of randomness)
     * @return one of {@code ctx.legalMoves()}, or {@code ctx.self()} to stay; any other answer is ignored by
     *         the engine and treated as "stay"
     */
    Position nextPosition(MovementContext ctx);
}
