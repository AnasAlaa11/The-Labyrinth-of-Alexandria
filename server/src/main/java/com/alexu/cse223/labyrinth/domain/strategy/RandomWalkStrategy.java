package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;
import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;

import java.util.List;
import java.util.Objects;

/**
 * Easy-level movement: choose uniformly from the enemy's legal adjacent destinations.
 *
 * <p>The strategy consumes exactly one value from the session's random source when at least one legal
 * destination exists. A boxed-in enemy stays in place without consuming randomness.</p>
 */
public final class RandomWalkStrategy implements EnemyMovementStrategy {

    /** {@inheritDoc} */
    @Override
    public Position nextPosition(MovementContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        List<Position> legal = ctx.legalMoves();
        if (legal.isEmpty()) {
            return ctx.self();
        }
        return legal.get(ctx.random().nextInt(legal.size()));
    }
}
