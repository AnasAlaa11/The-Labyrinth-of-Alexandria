package com.alexu.cse223.labyrinth.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PositionAndDirectionTest {

    @Test
    void translateMovesOneCellInEachDirection() {
        Position p = new Position(3, 3);
        assertEquals(new Position(3, 2), p.translate(Direction.UP));
        assertEquals(new Position(3, 4), p.translate(Direction.DOWN));
        assertEquals(new Position(2, 3), p.translate(Direction.LEFT));
        assertEquals(new Position(4, 3), p.translate(Direction.RIGHT));
    }

    @Test
    void manhattanIsSumOfAbsoluteDifferences() {
        assertEquals(7, new Position(1, 1).manhattan(new Position(5, 4)));
        assertEquals(0, new Position(2, 2).manhattan(new Position(2, 2)));
    }

    @Test
    void parseIgnoresCaseAndSpaces() {
        assertEquals(Direction.UP, Direction.parse("up"));
        assertEquals(Direction.LEFT, Direction.parse("  Left "));
    }

    @Test
    void parseRejectsUnknownOrMissingText() {
        assertThrows(IllegalArgumentException.class, () -> Direction.parse("north"));
        assertThrows(IllegalArgumentException.class, () -> Direction.parse(null));
    }

    @Test
    void cellTypePassabilityMatchesTheRules() {
        assertEquals(false, CellType.WALL.isHeroWalkable());
        assertEquals(true, CellType.WELL.isHeroWalkable());
        assertEquals(true, CellType.FLOOR.isEnemyPassable());
        assertEquals(false, CellType.WELL.isEnemyPassable());
        assertEquals(false, CellType.LOOPHOLE.isEnemyPassable());
        assertEquals(false, CellType.ENTRANCE.isEnemyPassable());
        assertEquals(false, CellType.EXIT.isEnemyPassable());
    }
}
