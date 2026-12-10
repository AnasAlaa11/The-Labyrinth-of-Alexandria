package com.alexu.cse223.labyrinth.domain.creation;

import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.InvalidMazeException;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.domain.model.Position;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Checks a maze definition before it is accepted into the catalogue: size 8 to 40 on both sides, a
 * well-formed structure (see {@link Maze#of}) and every EXIT reachable from the ENTRANCE.
 * Reachability is a breadth-first search where WALL and WELL block the way (a well would cost a life, so an exit
 * behind one is not really reachable) and a LOOPHOLE also leads to its partner (decision D-17).
 */
public final class MazeValidator {

    /** Smallest allowed width and height. */
    public static final int MIN_SIZE = 8;
    /** Largest allowed width and height. */
    public static final int MAX_SIZE = 40;

    /**
     * Validates a definition.
     *
     * @param def the raw maze data
     * @throws InvalidMazeException if the size is out of range, the structure is wrong (see {@link Maze#of}),
     *                              or some exit cannot be reached from the entrance
     */
    public void validate(MazeDefinition def) {
        if (def == null) {
            throw new InvalidMazeException("maze definition is missing");
        }
        CellType[][] cells = def.cells();
        if (cells == null || cells.length == 0 || cells[0] == null) {
            throw new InvalidMazeException("maze has no cells");
        }
        Map<Position, Position> loopholePairs = def.loopholePairs();
        if (loopholePairs != null) {
            for (Map.Entry<Position, Position> pair : loopholePairs.entrySet()) {
                if (pair.getKey() == null || pair.getValue() == null) {
                    throw new InvalidMazeException("a loophole pair is missing one of its endpoints");
                }
            }
        }
        int h = cells.length;
        int w = cells[0].length;
        if (w < MIN_SIZE || w > MAX_SIZE || h < MIN_SIZE || h > MAX_SIZE) {
            throw new InvalidMazeException("maze size " + w + "x" + h + " is outside " + MIN_SIZE + ".." + MAX_SIZE);
        }
        Maze maze = Maze.of(def);
        Set<Position> reached = reachableFromEntrance(maze);
        for (Position exit : maze.exits()) {
            if (!reached.contains(exit)) {
                throw new InvalidMazeException("exit " + exit + " cannot be reached from the entrance");
            }
        }
    }

    private Set<Position> reachableFromEntrance(Maze maze) {
        Set<Position> seen = new HashSet<>();
        Deque<Position> queue = new ArrayDeque<>();
        seen.add(maze.entrance());
        queue.add(maze.entrance());
        while (!queue.isEmpty()) {
            Position p = queue.poll();
            maze.partnerOf(p).ifPresent(partner -> {
                if (seen.add(partner)) {
                    queue.add(partner);
                }
            });
            for (Position n : maze.neighbors(p)) {
                CellType t = maze.typeAt(n);
                if (t != CellType.WALL && t != CellType.WELL && seen.add(n)) {
                    queue.add(n);
                }
            }
        }
        return seen;
    }
}
