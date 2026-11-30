package com.alexu.cse223.labyrinth.domain.model;

import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import java.util.ArrayList;
import java.util.List;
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
     * Cells the enemy may step to this turn: neighbours an enemy can walk on (FLOOR only) that no other
     * enemy occupies. The hero's cell counts as legal, because an enemy walking into the hero is a contact.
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
