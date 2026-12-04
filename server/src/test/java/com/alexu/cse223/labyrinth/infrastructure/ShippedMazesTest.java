package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import com.alexu.cse223.labyrinth.domain.creation.MazeValidator;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The two mazes we ship must load through the real adapters, pass the real validator and be findable by id. */
class ShippedMazesTest {

    private final MazeCatalogue catalogue = new MazeCatalogue(
            List.of(new JsonMazeAdapter("mazes/maze-01.json"), new LegacyTextMazeAdapter("mazes/maze-02.txt")),
            new MazeValidator());

    @Test
    void bothMazesLoadAndAreListedInOrder() {
        assertEquals(List.of("maze-01", "maze-02"), catalogue.all().stream().map(Maze::id).toList());
    }

    @Test
    void bothMazesCanBeFoundById() {
        assertEquals("The Great Library", catalogue.find("maze-01").orElseThrow().name());
        assertEquals("The Old Cistern", catalogue.find("maze-02").orElseThrow().name());
        assertTrue(catalogue.find("maze-03").isEmpty());
    }

    @Test
    void everyMazeUsesAllSixCellTypes() {
        for (Maze m : catalogue.all()) {
            Set<CellType> seen = EnumSet.noneOf(CellType.class);
            for (int y = 0; y < m.height(); y++) {
                for (int x = 0; x < m.width(); x++) {
                    seen.add(m.typeAt(new Position(x, y)));
                }
            }
            assertEquals(EnumSet.allOf(CellType.class), seen, m.id());
        }
    }

    @Test
    void everyMazeHasAReachableExitAndAtLeastOneLoopholePair() {
        for (Maze m : catalogue.all()) {
            assertFalse(m.exits().isEmpty(), m.id());
            assertTrue(m.partnerOf(firstLoophole(m)).isPresent(), m.id());
        }
    }

    private static Position firstLoophole(Maze m) {
        for (int y = 0; y < m.height(); y++) {
            for (int x = 0; x < m.width(); x++) {
                Position p = new Position(x, y);
                if (m.typeAt(p) == CellType.LOOPHOLE) {
                    return p;
                }
            }
        }
        throw new AssertionError("no loophole in " + m.id());
    }

    @Test
    void sizesAreInsideTheAllowedRange() {
        for (Maze m : catalogue.all()) {
            assertTrue(m.width() >= MazeValidator.MIN_SIZE && m.width() <= MazeValidator.MAX_SIZE);
            assertTrue(m.height() >= MazeValidator.MIN_SIZE && m.height() <= MazeValidator.MAX_SIZE);
        }
    }
}
