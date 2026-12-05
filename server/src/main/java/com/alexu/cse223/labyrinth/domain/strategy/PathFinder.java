package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;

import java.util.*;

/**
 * Deterministic breadth-first path search for the maze's unweighted, four-neighbour grid.
 *
 * <p>Neighbors are visited in the order supplied by {@link Maze#neighbors(Position)} (UP, DOWN, LEFT,
 * RIGHT). The returned path includes both endpoints. An unreachable target produces an empty list.</p>
 */
public final class PathFinder {

    private PathFinder() {
        // Utility class.
    }

    /**
     * Finds a shortest route that avoids blocked cells and cells the enemy cannot enter.
     *
     * <p>The start is accepted as the current position even if it appears in {@code blocked}; it is
     * never treated as a destination. The target is exempt from the blocked-cell rule so an enemy can
     * detect contact with the hero. ENTRANCE and EXIT are ordinary enemy-passable cells; WALL, WELL,
     * and LOOPHOLE remain forbidden even when one is supplied as the target.</p>
     *
     * @param maze immutable maze to search
     * @param from enemy's current position
     * @param to target position (normally the hero's position)
     * @param blocked cells occupied by other enemies; the supplied set is never modified
     * @return a path including {@code from} and {@code to}, a singleton when they are equal, or an
     *         empty list when no route exists
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if either endpoint is outside the maze
     */
    public static List<Position> shortestPath(Maze maze, Position from, Position to, Set<Position> blocked) {
        Objects.requireNonNull(maze, "maze");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(blocked, "blocked");
        if (!maze.inBounds(from)) {
            throw new IllegalArgumentException("start position outside the maze: " + from);
        }
        if (!maze.inBounds(to)) {
            throw new IllegalArgumentException("target position outside the maze: " + to);
        }
        if (from.equals(to)) {
            return List.of(from);
        }

        Queue<Position> frontier = new ArrayDeque<>();
        Set<Position> visited = new HashSet<>();
        Map<Position, Position> parentByPosition = new HashMap<>();
        frontier.add(from);
        visited.add(from);

        while (!frontier.isEmpty()) {
            Position current = frontier.remove();
            for (Position neighbor : maze.neighbors(current)) {
                if (visited.contains(neighbor)) {
                    continue;
                }

                boolean isGoal = neighbor.equals(to);
                CellType cellType = maze.typeAt(neighbor);
                boolean enemyPassable = cellType.isEnemyPassable();
                if (!enemyPassable) {
                    continue;
                }
                if (!isGoal && blocked.contains(neighbor)) {
                    continue;
                }

                visited.add(neighbor);
                parentByPosition.put(neighbor, current);
                if (isGoal) {
                    return reconstructPath(from, to, parentByPosition);
                }
                frontier.add(neighbor);
            }
        }
        return List.of();
    }

    private static List<Position> reconstructPath(
            Position from, Position to, Map<Position, Position> parentByPosition) {
        List<Position> reversed = new ArrayList<>();
        Position current = to;
        reversed.add(current);
        while (!current.equals(from)) {
            current = parentByPosition.get(current);
            if (current == null) {
                // Defensive guard: a discovered goal should always have a complete parent chain.
                return List.of();
            }
            reversed.add(current);
        }
        Collections.reverse(reversed);
        return List.copyOf(reversed);
    }
}
