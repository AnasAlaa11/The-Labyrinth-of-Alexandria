package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;
import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;

import java.util.List;
import java.util.Objects;

/**
 * Hard-level movement: recompute a deterministic shortest route to the hero on every turn and
 * propose its first step, provided that step remains legal in the current movement context.
 */
public final class ShortestPathChaseStrategy implements EnemyMovementStrategy {

    /**
     * Returns the first legal step on a shortest route to the hero.
     *
     * @param ctx the maze, actor positions, occupancy set, and session random source
     * @return the next legal step, or {@code ctx.self()} when the route has no next step / its first
     *         step is not currently legal
     */
    @Override
    public Position nextPosition(MovementContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        List<Position> path = PathFinder.shortestPath(ctx.maze(), ctx.self(), ctx.hero(), ctx.occupied());
        if (path.size() < 2) {
            return ctx.self();
        }

        Position proposedStep = path.get(1);
        return ctx.legalMoves().contains(proposedStep) ? proposedStep : ctx.self();
    }
}
