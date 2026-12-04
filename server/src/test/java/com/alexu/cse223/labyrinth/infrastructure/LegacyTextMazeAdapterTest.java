package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.domain.model.MazeLoadException;
import com.alexu.cse223.labyrinth.domain.model.Position;
import org.junit.jupiter.api.Test;

class LegacyTextMazeAdapterTest {

    @Test
    void translatesLegacySymbolsIntoCellTypes() {
        MazeDefinition d = new LegacyTextMazeAdapter("mazes/maze-02.txt").load();
        assertEquals("maze-02", d.id());
        assertEquals("The Old Cistern", d.name());
        assertEquals(11, d.cells().length);
        assertEquals(12, d.cells()[0].length);
        assertEquals(CellType.WALL, d.cells()[0][0]);
        assertEquals(CellType.ENTRANCE, d.cells()[1][1]);
        assertEquals(CellType.FLOOR, d.cells()[1][2]);
        assertEquals(CellType.WELL, d.cells()[5][4]);
        assertEquals(CellType.EXIT, d.cells()[9][10]);
        assertEquals(CellType.LOOPHOLE, d.cells()[7][2]);
    }

    @Test
    void convertsOneBasedLoopCoordinatesToZeroBased() {
        MazeDefinition d = new LegacyTextMazeAdapter("mazes/maze-02.txt").load();
        assertEquals(1, d.loopholePairs().size());
        assertEquals(new Position(7, 8), d.loopholePairs().get(new Position(2, 7)));
    }

    @Test
    void sourceNameMentionsTheFile() {
        assertTrue(new LegacyTextMazeAdapter("mazes/maze-02.txt").sourceName().contains("maze-02.txt"));
    }

    @Test
    void aMissingFileGivesAClearError() {
        MazeLoadException e = assertThrows(MazeLoadException.class,
                () -> new LegacyTextMazeAdapter("mazes/does-not-exist.txt").load());
        assertTrue(e.getMessage().contains("does-not-exist.txt"));
    }

    @Test
    void anUnknownSymbolIsRejectedWithItsPosition() {
        MazeLoadException e = assertThrows(MazeLoadException.class,
                () -> new LegacyTextMazeAdapter("maze-fixtures/bad-symbol.txt").load());
        assertTrue(e.getMessage().contains("'Z'"));
        assertTrue(e.getMessage().contains("(2,1)"));
    }
}
