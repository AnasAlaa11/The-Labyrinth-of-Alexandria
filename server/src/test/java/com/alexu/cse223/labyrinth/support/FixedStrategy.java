package com.alexu.cse223.labyrinth.support;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;
import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;
import java.util.ArrayDeque;
import java.util.Deque;

/** Test double: an enemy strategy that follows a prepared list of cells, then stays. Counts its calls. */
public final class FixedStrategy implements EnemyMovementStrategy {

    private final Deque<Position> path = new ArrayDeque<>();
    public int calls;

    public FixedStrategy(Position... path) {
        for (Position p : path) {
            this.path.add(p);
        }
    }

    @Override
    public Position nextPosition(MovementContext ctx) {
        calls++;
        return path.isEmpty() ? ctx.self() : path.poll();
    }
}
