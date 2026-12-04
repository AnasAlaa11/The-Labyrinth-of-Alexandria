package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.model.MazeLoadException;
import com.alexu.cse223.labyrinth.infrastructure.LegacyMazeTextReader.LegacyMaze;
import com.alexu.cse223.labyrinth.infrastructure.LegacyMazeTextReader.Loop;
import java.util.List;
import org.junit.jupiter.api.Test;

class LegacyMazeTextReaderTest {

    private final LegacyMazeTextReader reader = new LegacyMazeTextReader();

    private static final String GOOD = """
            LABYRINTH 1
            ; a comment
            ID old-1
            NAME Old One

            SIZE 4 3
            MAP
            ****
            *I.*
            ****
            END
            LOOP 2 2 3 2
            """;

    @Test
    void readsAllFieldsOfAGoodFile() {
        LegacyMaze m = reader.parse(GOOD);
        assertEquals("old-1", m.id());
        assertEquals("Old One", m.name());
        assertEquals(4, m.width());
        assertEquals(3, m.height());
        assertEquals(List.of("****", "*I.*", "****"), m.rows());
        assertEquals(List.of(new Loop(2, 2, 3, 2)), m.loops());
    }

    @Test
    void nameDefaultsToTheIdAndLoopLinesAreOptional() {
        LegacyMaze m = reader.parse("LABYRINTH 1\nID x\nSIZE 2 1\nMAP\n*I\nEND\n");
        assertEquals("x", m.name());
        assertTrue(m.loops().isEmpty());
    }

    @Test
    void rejectsAFileWithoutTheHeaderOrAnEmptyFile() {
        assertThrows(MazeLoadException.class, () -> reader.parse("ID x\nSIZE 1 1\nMAP\n*\nEND\n"));
        assertThrows(MazeLoadException.class, () -> reader.parse(""));
        assertThrows(MazeLoadException.class, () -> reader.parse("; only a comment\n"));
    }

    @Test
    void rejectsMissingIdOrMissingMap() {
        assertThrows(MazeLoadException.class, () -> reader.parse("LABYRINTH 1\nSIZE 2 1\nMAP\n*I\nEND\n"));
        assertThrows(MazeLoadException.class, () -> reader.parse("LABYRINTH 1\nID x\nSIZE 2 1\n"));
    }

    @Test
    void rejectsWrongRowLengthOrRowCount() {
        assertThrows(MazeLoadException.class, () -> reader.parse("LABYRINTH 1\nID x\nSIZE 3 1\nMAP\n*I\nEND\n"));
        assertThrows(MazeLoadException.class, () -> reader.parse("LABYRINTH 1\nID x\nSIZE 2 2\nMAP\n*I\nEND\n"));
    }

    @Test
    void rejectsAnUnclosedMapAndMapBeforeSize() {
        assertThrows(MazeLoadException.class, () -> reader.parse("LABYRINTH 1\nID x\nSIZE 2 1\nMAP\n*I\n"));
        assertThrows(MazeLoadException.class, () -> reader.parse("LABYRINTH 1\nID x\nMAP\n*I\nEND\n"));
    }

    @Test
    void rejectsBadNumbersUnknownDirectivesAndMissingValues() {
        assertThrows(MazeLoadException.class, () -> reader.parse("LABYRINTH 1\nID x\nSIZE a b\n"));
        assertThrows(MazeLoadException.class, () -> reader.parse("LABYRINTH 1\nID x\nSIZE 2\n"));
        assertThrows(MazeLoadException.class, () -> reader.parse("LABYRINTH 1\nID x\nLOOP 1 2 3\n"));
        assertThrows(MazeLoadException.class, () -> reader.parse("LABYRINTH 1\nCOLOUR red\n"));
        assertThrows(MazeLoadException.class, () -> reader.parse("LABYRINTH 1\nID\n"));
    }

    @Test
    void errorMessagesContainTheLineNumber() {
        MazeLoadException e = assertThrows(MazeLoadException.class,
                () -> reader.parse("LABYRINTH 1\nID x\nWHAT is this\n"));
        assertTrue(e.getMessage().contains("line 3"));
    }
}
