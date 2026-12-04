package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;
import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;

import java.util.List;
import java.util.Objects;

/**
 * Medium-level movement: chase the hero greedily while it is within a Manhattan sensing radius;
 * otherwise wander using the session's seeded random source.
 *
 * <p>Within the radius, only legal moves that strictly reduce the current Manhattan distance are
 * considered. The first best move in {@link MovementContext#legalMoves()} order wins a tie. If no
 * legal move improves the distance, this strategy stays in place (the provisional UQ-06 policy).</p>
 */
public final class GreedyChaseStrategy implements EnemyMovementStrategy {

    private final int radius;

    /**
     * Creates a greedy strategy with the supplied Manhattan sensing radius.
     *
     * @param radius inclusive sensing radius; must be non-negative
     * @throws IllegalArgumentException if {@code radius} is negative
     */
    public GreedyChaseStrategy(int radius) {
        if (radius < 0) {
            throw new IllegalArgumentException("radius must be non-negative");
        }
        this.radius = radius;
    }

    /**
     * Returns the enemy's next proposed position without mutating game state.
     *
     * @param ctx the immutable movement snapshot and session random source
     * @return a legal adjacent move, or the current position when no move is available / improves distance
     */
    @Override
    public Position nextPosition(MovementContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        List<Position> legal = ctx.legalMoves();
        if (legal.isEmpty()) {
            return ctx.self();
        }

        int currentDistance = ctx.self().manhattan(ctx.hero());
        if (currentDistance > radius) {
            return legal.get(ctx.random().nextInt(legal.size()));
        }

        Position bestMove = ctx.self();
        int bestDistance = currentDistance;
        for (Position candidate : legal) {
            int candidateDistance = candidate.manhattan(ctx.hero());
            if (candidateDistance < bestDistance) {
                bestMove = candidate;
                bestDistance = candidateDistance;
            }
        }
        return bestMove;
    }
}
