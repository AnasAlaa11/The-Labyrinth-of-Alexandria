package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import com.alexu.cse223.labyrinth.domain.creation.MazeValidator;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.port.MazeSource;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * The ten shipped JSON mazes (maze-01 .. maze-10) must load through the real {@link JsonMazeAdapter}, pass the
 * real {@link MazeValidator}, follow the editor file schema and be genuinely different from each other.
 *
 * <p>Layout variety is measured with structural indicators only (dimensions, open-cell ratio, junction and
 * dead-end counts), never with pixel or string-pattern assertions, so harmless edits do not break it.</p>
 */
class ShippedMazesTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private record Expected(String id, String title, int cols, int rows) { }

    private static final List<Expected> EXPECTED = List.of(
            new Expected("maze-01", "The Great Library", 15, 11),
            new Expected("maze-02", "The Scribes' Cell", 13, 13),
            new Expected("maze-03", "The Spiral Stair of Pharos", 19, 15),
            new Expected("maze-04", "The Hall of the Muses", 21, 17),
            new Expected("maze-05", "The Twin Courtyards", 25, 19),
            new Expected("maze-06", "The Archive of Papyri", 29, 21),
            new Expected("maze-07", "The Serpent Gallery", 21, 37),
            new Expected("maze-08", "The Four Wings of the Mouseion", 33, 25),
            new Expected("maze-09", "The Pharos Chambers", 37, 29),
            new Expected("maze-10", "The Heart of the Labyrinth", 39, 39));

    private final MazeCatalogue catalogue = new MazeCatalogue(shippedSources(), new MazeValidator());

    private static List<MazeSource> shippedSources() {
        return IntStream.rangeClosed(1, 10)
                .mapToObj(n -> (MazeSource) new JsonMazeAdapter(resource(n)))
                .toList();
    }

    private static String resource(int n) {
        return String.format("mazes/maze-%02d.json", n);
    }

    private static JsonNode rawFile(int n) throws IOException {
        try (InputStream in = ShippedMazesTest.class.getClassLoader().getResourceAsStream(resource(n))) {
            assertNotNull(in, resource(n));
            return JSON.readTree(in);
        }
    }

    // ---- catalogue checks -------------------------------------------------------------------------

    @Test
    void exactlyTenMazesAreListedInNumericOrder() {
        assertEquals(EXPECTED.stream().map(Expected::id).toList(), catalogue.all().stream().map(Maze::id).toList());
        assertEquals(10, catalogue.all().size());
    }

    @Test
    void titlesAndDimensionsMatchAndTitlesAreUnique() {
        Set<String> titles = new HashSet<>();
        for (Expected e : EXPECTED) {
            Maze m = catalogue.find(e.id()).orElseThrow();
            assertEquals(e.title(), m.name(), e.id());
            assertEquals(e.cols(), m.width(), e.id());
            assertEquals(e.rows(), m.height(), e.id());
            assertFalse(m.name().isBlank(), e.id());
            assertTrue(titles.add(m.name()), "duplicate title " + m.name());
        }
    }

    @Test
    void unknownIdsStayAbsentAndNoLegacyOrProceduralEntriesAreListed() {
        assertTrue(catalogue.find("maze-00").isEmpty());
        assertTrue(catalogue.find("maze-11").isEmpty());
        assertTrue(catalogue.find("maze-dfs").isEmpty());
        assertTrue(catalogue.find("maze-prim").isEmpty());
        assertTrue(catalogue.find("maze-rooms").isEmpty());
        assertTrue(catalogue.find(null).isEmpty());
    }

    @Test
    void theProductionRegistryExposesTheSameTenMazes() {
        List<Maze> shipped = GameRegistry.getInstance().mazeCatalogue().all();
        assertEquals(EXPECTED.stream().map(Expected::id).toList(), shipped.stream().map(Maze::id).toList());
        for (int i = 0; i < shipped.size(); i++) {
            assertEquals(EXPECTED.get(i).title(), shipped.get(i).name());
            assertEquals(EXPECTED.get(i).cols(), shipped.get(i).width());
            assertEquals(EXPECTED.get(i).rows(), shipped.get(i).height());
        }
    }

    // ---- file and schema checks -------------------------------------------------------------------

    @Test
    void everyFileFollowsTheEditorSchema() throws IOException {
        for (int n = 1; n <= 10; n++) {
            JsonNode f = rawFile(n);
            String id = String.format("maze-%02d", n);
            List<String> keys = new java.util.ArrayList<>();
            f.fieldNames().forEachRemaining(keys::add);
            assertEquals(List.of("mazeId", "title", "cols", "rows", "grid", "portals"), keys, id);
            assertEquals(id, f.get("mazeId").asText(), id);
            assertTrue(f.get("title").isTextual() && !f.get("title").asText().isBlank(), id);
            int cols = f.get("cols").asInt();
            int rows = f.get("rows").asInt();
            assertTrue(f.get("cols").isInt() && f.get("rows").isInt(), id);
            assertTrue(cols >= 8 && cols <= 40 && rows >= 8 && rows <= 40, id + " size " + cols + "x" + rows);
            JsonNode grid = f.get("grid");
            assertTrue(grid.isArray(), id);
            assertEquals(rows, grid.size(), id);
            int s = 0;
            int x = 0;
            int o = 0;
            int l = 0;
            for (JsonNode row : grid) {
                String r = row.asText();
                assertEquals(cols, r.length(), id + " ragged row");
                for (char c : r.toCharArray()) {
                    assertTrue("#.SXOL".indexOf(c) >= 0, id + " unknown tile '" + c + "'");
                    s += c == 'S' ? 1 : 0;
                    x += c == 'X' ? 1 : 0;
                    o += c == 'O' ? 1 : 0;
                    l += c == 'L' ? 1 : 0;
                }
            }
            assertEquals(1, s, id + " entrances");
            assertEquals(1, x, id + " exits");
            assertTrue(o >= 1, id + " needs a well");
            assertTrue(l >= 2 && l % 2 == 0, id + " loophole cells");
            JsonNode portals = f.get("portals");
            assertTrue(portals.isArray() && portals.size() >= 1, id);
            assertEquals(l, portals.size() * 2, id + " every L belongs to exactly one pair");
            Set<String> endpoints = new HashSet<>();
            for (JsonNode p : portals) {
                List<String> pk = new java.util.ArrayList<>();
                p.fieldNames().forEachRemaining(pk::add);
                assertEquals(List.of("fromX", "fromY", "toX", "toY"), pk, id);
                for (String[] end : new String[][] {{"fromX", "fromY"}, {"toX", "toY"}}) {
                    int px = p.get(end[0]).asInt();
                    int py = p.get(end[1]).asInt();
                    assertTrue(px >= 0 && px < cols && py >= 0 && py < rows, id + " portal out of range");
                    assertEquals('L', grid.get(py).asText().charAt(px), id + " portal endpoint is not an L");
                    assertTrue(endpoints.add(px + "," + py), id + " portal endpoint reused");
                }
                assertFalse(p.get("fromX").asInt() == p.get("toX").asInt()
                        && p.get("fromY").asInt() == p.get("toY").asInt(), id + " self portal");
            }
        }
    }

    @Test
    void outerBoundaryIsSolidWall() {
        for (Maze m : catalogue.all()) {
            for (int x = 0; x < m.width(); x++) {
                assertEquals(CellType.WALL, m.typeAt(new Position(x, 0)), m.id());
                assertEquals(CellType.WALL, m.typeAt(new Position(x, m.height() - 1)), m.id());
            }
            for (int y = 0; y < m.height(); y++) {
                assertEquals(CellType.WALL, m.typeAt(new Position(0, y)), m.id());
                assertEquals(CellType.WALL, m.typeAt(new Position(m.width() - 1, y)), m.id());
            }
        }
    }

    // ---- gameplay validity -------------------------------------------------------------------------

    @Test
    void everyMazePassesTheRealValidatorUnchanged() {
        MazeValidator validator = new MazeValidator();
        for (int n = 1; n <= 10; n++) {
            MazeDefinition def = new JsonMazeAdapter(resource(n)).load();
            validator.validate(def);
        }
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
            assertEquals(1, m.exits().size(), m.id());
            assertTrue(reachable(m).contains(m.exits().get(0)), m.id());
            assertTrue(m.partnerOf(firstLoophole(m)).isPresent(), m.id());
        }
    }

    @Test
    void noWalkableCellIsSealedOffFromTheEntrance() {
        for (Maze m : catalogue.all()) {
            Set<Position> reached = reachable(m);
            for (int y = 0; y < m.height(); y++) {
                for (int x = 0; x < m.width(); x++) {
                    Position p = new Position(x, y);
                    CellType t = m.typeAt(p);
                    if (t != CellType.WALL && t != CellType.WELL) {
                        assertTrue(reached.contains(p), m.id() + " sealed cell " + p);
                    }
                }
            }
        }
    }

    // ---- content diversity -------------------------------------------------------------------------

    @Test
    void sizesAreInsideTheAllowedRangeAndVaried() {
        Set<String> dims = new HashSet<>();
        boolean square = false;
        boolean rectangular = false;
        boolean wide = false;
        boolean tall = false;
        for (Maze m : catalogue.all()) {
            assertTrue(m.width() >= MazeValidator.MIN_SIZE && m.width() <= MazeValidator.MAX_SIZE);
            assertTrue(m.height() >= MazeValidator.MIN_SIZE && m.height() <= MazeValidator.MAX_SIZE);
            dims.add(m.width() + "x" + m.height());
            square |= m.width() == m.height();
            rectangular |= m.width() != m.height();
            wide |= m.width() > m.height();
            tall |= m.height() > m.width();
        }
        assertTrue(dims.size() >= 8, "distinct (cols, rows) pairs: " + dims);
        assertTrue(square && rectangular && wide && tall);
    }

    @Test
    void layoutsAreDistinctAndStructurallyVaried() {
        Set<String> fingerprints = new HashSet<>();
        for (Maze m : catalogue.all()) {
            int open = 0;
            int junctions = 0;
            int deadEnds = 0;
            StringBuilder sb = new StringBuilder();
            for (int y = 0; y < m.height(); y++) {
                for (int x = 0; x < m.width(); x++) {
                    Position p = new Position(x, y);
                    CellType t = m.typeAt(p);
                    sb.append(t.ordinal());
                    if (t == CellType.WALL) {
                        continue;
                    }
                    open++;
                    long openNeighbours = m.neighbors(p).stream().filter(n -> m.typeAt(n) != CellType.WALL).count();
                    junctions += openNeighbours >= 3 ? 1 : 0;
                    deadEnds += openNeighbours == 1 ? 1 : 0;
                }
            }
            double ratio = (double) open / (m.width() * m.height());
            assertTrue(ratio > 0.30 && ratio < 0.70, m.id() + " open-cell ratio " + ratio);
            assertTrue(junctions >= 3, m.id() + " junctions " + junctions);
            assertTrue(deadEnds >= 2, m.id() + " dead ends " + deadEnds);
            assertTrue(fingerprints.add(sb.toString()), m.id() + " duplicates another layout");
        }
    }

    // ---- helpers -----------------------------------------------------------------------------------

    /** Same search rule as the production validator: walls and wells block, loopholes jump to their partner. */
    private static Set<Position> reachable(Maze m) {
        Set<Position> seen = new HashSet<>();
        Deque<Position> queue = new ArrayDeque<>();
        seen.add(m.entrance());
        queue.add(m.entrance());
        while (!queue.isEmpty()) {
            Position p = queue.poll();
            m.partnerOf(p).ifPresent(q -> {
                if (seen.add(q)) {
                    queue.add(q);
                }
            });
            for (Position n : m.neighbors(p)) {
                CellType t = m.typeAt(n);
                if (t != CellType.WALL && t != CellType.WELL && seen.add(n)) {
                    queue.add(n);
                }
            }
        }
        return seen;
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
}
