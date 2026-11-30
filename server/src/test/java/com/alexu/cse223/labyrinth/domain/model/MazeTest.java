package com.alexu.cse223.labyrinth.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.List;
import org.junit.jupiter.api.Test;

class MazeTest {

    private final Maze maze = TestMazes.of(
            "#######",
            "#S.1..#",
            "#E.1.W#",
            "#######");

    @Test
    void findsEntranceExitsAndSize() {
        assertEquals(new Position(1, 1), maze.entrance());
        assertEquals(List.of(new Position(1, 2)), maze.exits());
        assertEquals(7, maze.width());
        assertEquals(4, maze.height());
    }

    @Test
    void typeAtAndBounds() {
        assertEquals(CellType.WELL, maze.typeAt(new Position(5, 2)));
        assertTrue(maze.inBounds(new Position(0, 0)));
        assertFalse(maze.inBounds(new Position(7, 0)));
        assertFalse(maze.inBounds(new Position(0, -1)));
        assertThrows(IllegalArgumentException.class, () -> maze.typeAt(new Position(-1, 0)));
    }

    @Test
    void loopholesArePairedBothWays() {
        assertEquals(new Position(3, 2), maze.partnerOf(new Position(3, 1)).orElseThrow());
        assertEquals(new Position(3, 1), maze.partnerOf(new Position(3, 2)).orElseThrow());
        assertTrue(maze.partnerOf(new Position(2, 1)).isEmpty());
    }

    @Test
    void neighboursAreInFixedOrderAndStayOnTheGrid() {
        assertEquals(List.of(new Position(2, 1), new Position(2, 3), new Position(1, 2), new Position(3, 2)),
                maze.neighbors(new Position(2, 2)));
        assertEquals(2, maze.neighbors(new Position(0, 0)).size());
    }

    @Test
    void rejectsMissingEntranceTwoEntrancesAndMissingExit() {
        assertThrows(InvalidMazeException.class, () -> TestMazes.of("###", "#E#", "###"));
        assertThrows(InvalidMazeException.class, () -> TestMazes.of("####", "#SS#", "#E##"));
        assertThrows(InvalidMazeException.class, () -> TestMazes.of("###", "#S#", "###"));
    }

    @Test
    void rejectsUnpairedLoophole() {
        assertThrows(InvalidMazeException.class, () -> TestMazes.of("#####", "#S1E#", "#####"));
    }

    @Test
    void rejectsRaggedGrid() {
        CellType[][] ragged = {{CellType.ENTRANCE, CellType.EXIT}, {CellType.FLOOR}};
        assertThrows(InvalidMazeException.class,
                () -> Maze.of(new MazeDefinition("r", "r", ragged, java.util.Map.of())));
    }

    @Test
    void rejectsPairPointingAtANonLoophole() {
        CellType[][] cells = {{CellType.ENTRANCE, CellType.EXIT, CellType.FLOOR}};
        assertThrows(InvalidMazeException.class, () -> Maze.of(new MazeDefinition("p", "p", cells,
                java.util.Map.of(new Position(0, 0), new Position(2, 0)))));
    }
}
