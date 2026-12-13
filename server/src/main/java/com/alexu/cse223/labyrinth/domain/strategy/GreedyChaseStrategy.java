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
 * <p>Within the radius, the strategy chooses the legal neighbour with the smallest Manhattan
 * distance. It prefers a move that reduces the distance, but if walls or occupied cells make
 * that impossible it still takes the best available legal step instead of freezing. The first
 * best move in {@link MovementContext#legalMoves()} order wins a tie.</p>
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
     * @return the best legal adjacent move, or the current position when no legal move exists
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

        Position bestMove = legal.get(0);
        int bestDistance = bestMove.manhattan(ctx.hero());
        for (int i = 1; i < legal.size(); i++) {
            Position candidate = legal.get(i);
            int candidateDistance = candidate.manhattan(ctx.hero());
            if (candidateDistance < bestDistance) {
                bestMove = candidate;
                bestDistance = candidateDistance;
            }
        }
        return bestMove;
    }
}
