package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Everything a movement strategy may look at when it decides one move.
 *
 * @param self     the enemy's current cell
 * @param hero     the hero's current cell
 * @param maze     the maze
 * @param occupied cells taken by the OTHER enemies (the enemy itself is not in this set)
 * @param random   injected randomness; strategies must never call {@code Math.random()}
 */
public record MovementContext(Position self, Position hero, Maze maze, Set<Position> occupied, RandomSource random) {

    /**
     * Captures the state needed for one strategy decision. The occupancy set is copied so callers cannot
     * change the legal-move result after this context has been created. Any accidental inclusion of the
     * current enemy's own cell is removed to preserve the "other enemies only" contract.
     *
     * @throws NullPointerException if any required value or occupied set is {@code null}
     */
    public MovementContext {
        Objects.requireNonNull(self, "self");
        Objects.requireNonNull(hero, "hero");
        Objects.requireNonNull(maze, "maze");
        Objects.requireNonNull(random, "random");
        Set<Position> otherOccupants = new HashSet<>(Objects.requireNonNull(occupied, "occupied"));
        otherOccupants.remove(self);
        occupied = Set.copyOf(otherOccupants);
    }

    /**
     * Cells the enemy may step to this turn: neighbours whose type is enemy-passable (FLOOR, ENTRANCE,
     * or EXIT) and that no other enemy occupies. WALL, WELL, and LOOPHOLE are never legal. The hero's
     * cell counts as legal, because an enemy walking into the hero is a contact.
     * The order is UP, DOWN, LEFT, RIGHT.
     *
     * @return a new list, empty if the enemy is boxed in
     */
    public List<Position> legalMoves() {
        List<Position> result = new ArrayList<>(4);
        for (Position n : maze.neighbors(self)) {
            if (maze.typeAt(n).isEnemyPassable() && !occupied.contains(n)) {
                result.add(n);
            }
        }
        return result;
    }
}
