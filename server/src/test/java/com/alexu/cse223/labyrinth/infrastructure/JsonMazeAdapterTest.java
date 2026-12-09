package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.domain.model.MazeLoadException;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.infrastructure.EditorMazeFile.Portal;
import java.util.List;
import org.junit.jupiter.api.Test;

class JsonMazeAdapterTest {

    private static EditorMazeFile small(String id, List<String> grid, List<Portal> portals) {
        return new EditorMazeFile(id, "Small", grid.get(0).length(), grid.size(), grid, portals);
    }

    @Test
    void readsTheShippedEditorFile() {
        MazeDefinition d = new JsonMazeAdapter("mazes/maze-01.json").load();
        assertEquals("maze-01", d.id());
        assertEquals("The Great Library", d.name());
        assertEquals(11, d.cells().length);
        assertEquals(15, d.cells()[0].length);
        assertEquals(CellType.ENTRANCE, d.cells()[1][1]);
        assertEquals(CellType.WELL, d.cells()[7][4]);
        assertEquals(CellType.EXIT, d.cells()[9][13]);
        assertEquals(new Position(12, 5), d.loopholePairs().get(new Position(1, 9)));
    }

    @Test
    void translatesEverySymbolOfTheEditorVocabulary() {
        MazeDefinition d = new JsonMazeAdapter(small("t", List.of("#.SXOL", "L#####"),
                List.of(new Portal(5, 0, 0, 1)))).load();
        CellType[] row = d.cells()[0];
        assertEquals(List.of(CellType.WALL, CellType.FLOOR, CellType.ENTRANCE, CellType.EXIT, CellType.WELL,
                CellType.LOOPHOLE), List.of(row));
        assertEquals(new Position(0, 1), d.loopholePairs().get(new Position(5, 0)));
    }

    @Test
    void titleDefaultsToTheIdWhenMissing() {
        EditorMazeFile f = new EditorMazeFile("only-id", null, 2, 1, List.of("S."), null);
        MazeDefinition d = new JsonMazeAdapter(f).load();
        assertEquals("only-id", d.name());
        assertTrue(d.loopholePairs().isEmpty());
    }

    @Test
    void rejectsAnUnknownTileWithItsPosition() {
        MazeLoadException e = assertThrows(MazeLoadException.class,
                () -> new JsonMazeAdapter(small("t", List.of("#?#"), List.of())).load());
        assertTrue(e.getMessage().contains("'?'"));
        assertTrue(e.getMessage().contains("(1,0)"));
    }

    @Test
    void rejectsNonPositiveDimensionsAndNullPortalEntriesAsMazeLoadErrors() {
        assertThrows(MazeLoadException.class,
                () -> new JsonMazeAdapter(new EditorMazeFile("bad", "Bad", -1, 1, List.of("."), List.of())).load());
        assertThrows(MazeLoadException.class,
                () -> new JsonMazeAdapter(new EditorMazeFile("bad", "Bad", 1, 1, List.of("."),
                        java.util.Arrays.asList((Portal) null))).load());
        assertThrows(NullPointerException.class, () -> new JsonMazeAdapter((EditorMazeFile) null));
    }

    @Test
    void rejectsInconsistentDimensionsAndMissingParts() {
        assertThrows(MazeLoadException.class,
                () -> new JsonMazeAdapter(new EditorMazeFile("t", "t", 3, 2, List.of("###"), List.of())).load());
        assertThrows(MazeLoadException.class,
                () -> new JsonMazeAdapter(new EditorMazeFile("t", "t", 4, 1, List.of("###"), List.of())).load());
        assertThrows(MazeLoadException.class,
                () -> new JsonMazeAdapter(new EditorMazeFile(" ", "t", 3, 1, List.of("###"), List.of())).load());
        assertThrows(MazeLoadException.class,
                () -> new JsonMazeAdapter(new EditorMazeFile("t", "t", 3, 1, null, List.of())).load());
        assertThrows(MazeLoadException.class,
                () -> new JsonMazeAdapter(new EditorMazeFile("t", "t", 0, 0, List.of(), List.of())).load());
    }

    @Test
    void aMissingFileGivesAClearError() {
        MazeLoadException e = assertThrows(MazeLoadException.class,
                () -> new JsonMazeAdapter("mazes/nope.json").load());
        assertTrue(e.getMessage().contains("nope.json"));
    }

    @Test
    void aMalformedJsonFileGivesAClearError() {
        MazeLoadException e = assertThrows(MazeLoadException.class,
                () -> new JsonMazeAdapter("maze-fixtures/malformed.json").load());
        assertTrue(e.getMessage().contains("malformed.json"));
    }

    @Test
    void sourceNameMentionsTheFile() {
        assertTrue(new JsonMazeAdapter("mazes/maze-01.json").sourceName().contains("maze-01.json"));
    }
}
