package com.alexu.cse223.labyrinth.domain.creation;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.InvalidMazeException;
import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MazeValidatorTest {

    private final MazeValidator validator = new MazeValidator();

    @Test
    void acceptsAnOpenEightByEightMaze() {
        assertDoesNotThrow(() -> validator.validate(TestMazes.definition(
                "########",
                "#S.....#",
                "#......#",
                "#......#",
                "#......#",
                "#......#",
                "#.....E#",
                "########")));
    }

    @Test
    void rejectsMazesThatAreTooSmallOrTooBig() {
        assertThrows(InvalidMazeException.class, () -> validator.validate(blank(7, 8)));
        assertThrows(InvalidMazeException.class, () -> validator.validate(blank(8, 7)));
        assertThrows(InvalidMazeException.class, () -> validator.validate(blank(41, 8)));
        assertThrows(InvalidMazeException.class, () -> validator.validate(blank(8, 41)));
        assertDoesNotThrow(() -> validator.validate(blank(40, 40)));
        assertDoesNotThrow(() -> validator.validate(blank(8, 8)));
    }

    @Test
    void rejectsAnExitCutOffByAWall() {
        assertThrows(InvalidMazeException.class, () -> validator.validate(TestMazes.definition(
                "########",
                "#S..#..#",
                "#...#..#",
                "#...#..#",
                "#...#..#",
                "#...#..#",
                "#...#.E#",
                "########")));
    }

    @Test
    void rejectsAnExitThatCanOnlyBeReachedThroughWells() {
        assertThrows(InvalidMazeException.class, () -> validator.validate(TestMazes.definition(
                "########",
                "#S..W..#",
                "#...W..#",
                "#...W..#",
                "#...W..#",
                "#...W..#",
                "#...W.E#",
                "########")));
    }

    @Test
    void acceptsAnExitReachedThroughALoophole() {
        assertDoesNotThrow(() -> validator.validate(TestMazes.definition(
                "########",
                "#S1.#1.#",
                "#...#..#",
                "#...#..#",
                "#...#..#",
                "#...#..#",
                "#...#.E#",
                "########")));
    }

    @Test
    void rejectsAnUnpairedLoopholeAndAMissingEntranceOrExit() {
        assertThrows(InvalidMazeException.class, () -> validator.validate(TestMazes.definition(
                "########", "#S1...E#", "#......#", "#......#", "#......#", "#......#", "#......#", "########")));
        assertThrows(InvalidMazeException.class, () -> validator.validate(TestMazes.definition(
                "########", "#......#", "#......#", "#......#", "#......#", "#......#", "#.....E#", "########")));
        assertThrows(InvalidMazeException.class, () -> validator.validate(TestMazes.definition(
                "########", "#S.....#", "#......#", "#......#", "#......#", "#......#", "#......#", "########")));
    }

    private static MazeDefinition blank(int w, int h) {
        CellType[][] cells = new CellType[h][w];
        for (CellType[] row : cells) {
            Arrays.fill(row, CellType.FLOOR);
        }
        cells[0][0] = CellType.ENTRANCE;
        cells[h - 1][w - 1] = CellType.EXIT;
        return new MazeDefinition("b", "blank", cells, Map.of());
    }
}
