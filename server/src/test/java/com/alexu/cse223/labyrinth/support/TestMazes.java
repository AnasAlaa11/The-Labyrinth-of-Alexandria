package com.alexu.cse223.labyrinth.support;

import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.domain.model.Position;
import java.util.HashMap;
import java.util.Map;

/**
 * Test helper that builds mazes from text rows. Legend: '#' wall, '.' floor, 'S' entrance, 'E' exit,
 * 'W' well, and a digit '1'-'9' for a loophole (the same digit must appear exactly twice = one pair).
 */
public final class TestMazes {

    private TestMazes() {
    }

    public static MazeDefinition definition(String... rows) {
        CellType[][] cells = new CellType[rows.length][rows[0].length()];
        Map<Character, Position> firstOfPair = new HashMap<>();
        Map<Position, Position> pairs = new HashMap<>();
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                char c = rows[y].charAt(x);
                cells[y][x] = switch (c) {
                    case '#' -> CellType.WALL;
                    case '.' -> CellType.FLOOR;
                    case 'S' -> CellType.ENTRANCE;
                    case 'E' -> CellType.EXIT;
                    case 'W' -> CellType.WELL;
                    default -> {
                        Position here = new Position(x, y);
                        Position other = firstOfPair.remove(c);
                        if (other == null) {
                            firstOfPair.put(c, here);
                        } else {
                            pairs.put(other, here);
                        }
                        yield CellType.LOOPHOLE;
                    }
                };
            }
        }
        return new MazeDefinition("test", "test maze", cells, pairs);
    }

    public static Maze of(String... rows) {
        return Maze.of(definition(rows));
    }
}
