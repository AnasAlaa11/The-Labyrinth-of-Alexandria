package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.creation.MazeValidator;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import org.junit.jupiter.api.Test;

class PatternMazeSourceTest {

    private final MazeValidator validator = new MazeValidator();

    @Test
    void everyPatternProducesAValidReachableMazeWithinTheRequiredDimensions() {
        for (PatternMazeSource.Pattern pattern : PatternMazeSource.Pattern.values()) {
            MazeDefinition definition = new PatternMazeSource(
                    "generated-" + pattern.name().toLowerCase(),
                    "Generated " + pattern,
                    pattern,
                    22301L).load();

            validator.validate(definition);
            Maze maze = Maze.of(definition);

            assertTrue(maze.width() >= 8 && maze.width() <= 40);
            assertTrue(maze.height() >= 8 && maze.height() <= 40);
            assertEquals(CellType.ENTRANCE, maze.typeAt(maze.entrance()));
            assertTrue(maze.exits().stream().allMatch(p -> maze.typeAt(p) == CellType.EXIT));
        }
    }

    @Test
    void samePatternAndSeedProduceIdenticalCells() {
        MazeDefinition first = new PatternMazeSource("a", "A",
                PatternMazeSource.Pattern.RANDOMIZED_PRIM, 42L).load();
        MazeDefinition second = new PatternMazeSource("b", "B",
                PatternMazeSource.Pattern.RANDOMIZED_PRIM, 42L).load();

        assertTrue(java.util.Arrays.deepEquals(first.cells(), second.cells()));
    }

    @Test
    void differentAlgorithmsProduceDifferentLayouts() {
        MazeDefinition depthFirst = new PatternMazeSource("dfs", "DFS",
                PatternMazeSource.Pattern.DEPTH_FIRST, 42L).load();
        MazeDefinition prim = new PatternMazeSource("prim", "Prim",
                PatternMazeSource.Pattern.RANDOMIZED_PRIM, 42L).load();

        assertNotEquals(java.util.Arrays.deepToString(depthFirst.cells()),
                java.util.Arrays.deepToString(prim.cells()));
    }
}
