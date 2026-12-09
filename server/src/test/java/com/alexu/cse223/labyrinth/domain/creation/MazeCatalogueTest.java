package com.alexu.cse223.labyrinth.domain.creation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.domain.model.MazeLoadException;
import com.alexu.cse223.labyrinth.domain.port.MazeSource;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.List;
import org.junit.jupiter.api.Test;

class MazeCatalogueTest {

    private static final String[] OPEN_ROWS = {
            "########",
            "#S.....#",
            "#......#",
            "#......#",
            "#......#",
            "#......#",
            "#.....E#",
            "########"};

    /** A source that returns a prepared definition. */
    private static MazeSource source(String name, MazeDefinition def) {
        return new MazeSource() {
            @Override
            public String sourceName() {
                return name;
            }

            @Override
            public MazeDefinition load() {
                return def;
            }
        };
    }

    private static MazeDefinition withId(String id) {
        MazeDefinition d = TestMazes.definition(OPEN_ROWS);
        return new MazeDefinition(id, "maze " + id, d.cells(), d.loopholePairs());
    }

    private MazeCatalogue catalogue(MazeSource... sources) {
        return new MazeCatalogue(List.of(sources), new MazeValidator());
    }

    @Test
    void loadsEverySourceAndKeepsTheSourceOrder() {
        MazeCatalogue c = catalogue(source("a", withId("one")), source("b", withId("two")));
        assertEquals(List.of("one", "two"), c.all().stream().map(m -> m.id()).toList());
    }

    @Test
    void findReturnsTheMazeWithThatId() {
        MazeCatalogue c = catalogue(source("a", withId("one")), source("b", withId("two")));
        assertEquals("maze two", c.find("two").orElseThrow().name());
        assertEquals(8, c.find("one").orElseThrow().width());
    }

    @Test
    void findReturnsEmptyForUnknownOrMissingId() {
        MazeCatalogue c = catalogue(source("a", withId("one")));
        assertTrue(c.find("nope").isEmpty());
        assertTrue(c.find(null).isEmpty());
    }

    @Test
    void anEmptyListOfSourcesGivesAnEmptyCatalogue() {
        assertTrue(catalogue().all().isEmpty());
    }

    @Test
    void duplicateIdsAreRejectedAndTheMessageNamesTheSecondSource() {
        MazeLoadException e = assertThrows(MazeLoadException.class,
                () -> catalogue(source("first", withId("same")), source("second", withId("same"))));
        assertTrue(e.getMessage().contains("duplicate"));
        assertTrue(e.getMessage().contains("second"));
        assertTrue(e.getMessage().contains("same"));
    }

    @Test
    void anInvalidMazeIsRejectedWithTheSourceName() {
        MazeDefinition tooSmall = TestMazes.definition("#####", "#S.E#", "#####");
        MazeLoadException e = assertThrows(MazeLoadException.class, () -> catalogue(source("tiny-file", tooSmall)));
        assertTrue(e.getMessage().contains("tiny-file"));
        assertTrue(e.getMessage().contains("size"));
    }

    @Test
    void aMazeWithAnUnreachableExitIsRejected() {
        MazeDefinition blocked = TestMazes.definition(
                "########", "#S..#..#", "#...#..#", "#...#..#", "#...#..#", "#...#..#", "#...#.E#", "########");
        assertThrows(MazeLoadException.class, () -> catalogue(source("blocked", blocked)));
    }

    @Test
    void aMazeWithoutAnIdIsRejected() {
        MazeDefinition noId = withId("  ");
        assertThrows(MazeLoadException.class, () -> catalogue(source("noid", noId)));
    }

    @Test
    void aSourceReturningNoDefinitionGivesAClearErrorWithItsName() {
        MazeLoadException error = assertThrows(MazeLoadException.class,
                () -> catalogue(source("empty-source", null)));
        assertTrue(error.getMessage().contains("empty-source"));
        assertTrue(error.getMessage().contains("no definition"));
    }

    @Test
    void aSourceThatCannotLoadGivesAClearErrorWithItsName() {
        MazeSource missing = new MazeSource() {
            @Override
            public String sourceName() {
                return "missing.json";
            }

            @Override
            public MazeDefinition load() {
                throw new MazeLoadException("file not found");
            }
        };
        MazeLoadException e = assertThrows(MazeLoadException.class, () -> catalogue(missing));
        assertTrue(e.getMessage().contains("missing.json"));
        assertTrue(e.getMessage().contains("file not found"));
    }

    @Test
    void theListReturnedByAllIsASnapshot() {
        MazeCatalogue c = catalogue(source("a", withId("one")));
        assertThrows(UnsupportedOperationException.class, () -> c.all().add(null));
    }

    @Test
    void aFailedReloadKeepsThePreviousMazes() {
        boolean[] broken = {false};
        MazeSource flaky = new MazeSource() {
            @Override
            public String sourceName() {
                return "flaky";
            }

            @Override
            public MazeDefinition load() {
                if (broken[0]) {
                    throw new MazeLoadException("disk gone");
                }
                return withId("one");
            }
        };
        MazeCatalogue c = catalogue(flaky);
        broken[0] = true;
        assertThrows(MazeLoadException.class, c::loadAll);
        assertFalse(c.all().isEmpty());
        assertTrue(c.find("one").isPresent());
    }
}
