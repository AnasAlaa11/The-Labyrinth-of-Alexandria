package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;
import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;
import java.util.List;

/**
 * Easy level: the enemy wanders blindly, choosing uniformly among its legal neighbours. It draws exactly one
 * {@code nextInt} per turn, and none when it has nowhere to go (then it stays).
 */
public final class RandomWalkStrategy implements EnemyMovementStrategy {

    @Override
    public Position nextPosition(MovementContext ctx) {
        List<Position> legal = ctx.legalMoves();
        if (legal.isEmpty()) {
            return ctx.self();
        }
        return legal.get(ctx.random().nextInt(legal.size()));
    }
}
