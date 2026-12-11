package com.alexu.cse223.labyrinth.infrastructure;

import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.domain.model.MazeLoadException;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.port.MazeSource;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Adapter pattern: makes a level-editor JSON file ({@link EditorMazeFile}, the adaptee) look like a
 * {@link MazeSource}. The real work is the translation: editor symbols become {@link CellType}s and editor
 * portals become the loophole pairs of a {@link MazeDefinition}. The file is read lazily on the first
 * {@link #load()}, so a missing file is reported by the catalogue together with the source name.
 */
public final class JsonMazeAdapter implements MazeSource {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final String resource;
    private EditorMazeFile file;

    /**
     * Creates an adapter that reads a JSON file from the classpath when it is first needed.
     *
     * @param resource classpath location, for example {@code "mazes/maze-01.json"}
     */
    public JsonMazeAdapter(String resource) {
        this.resource = Objects.requireNonNull(resource, "resource");
        if (resource.isBlank()) {
            throw new IllegalArgumentException("resource must not be blank");
        }
    }

    /**
     * Creates an adapter around an editor file that is already in memory.
     *
     * @param file the adaptee
     */
    public JsonMazeAdapter(EditorMazeFile file) {
        this.resource = "in-memory editor file";
        this.file = Objects.requireNonNull(file, "file");
    }

    /** {@inheritDoc} */
    @Override
    public String sourceName() {
        return "editor-json:" + resource;
    }

    /** {@inheritDoc} */
    @Override
    public MazeDefinition load() {
        EditorMazeFile f = file != null ? file : readFile();
        return convert(f);
    }

    private EditorMazeFile readFile() {
        try (InputStream in = JsonMazeAdapter.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new MazeLoadException("maze file not found on the classpath: " + resource);
            }
            file = MAPPER.readValue(in, EditorMazeFile.class);
            return file;
        } catch (IOException e) {
            throw new MazeLoadException("cannot read maze file " + resource + ": " + e.getMessage(), e);
        }
    }

    private static MazeDefinition convert(EditorMazeFile f) {
        if (f == null || f.mazeId() == null || f.mazeId().isBlank()) {
            throw new MazeLoadException("editor file has no mazeId");
        }
        if (f.cols() < 1 || f.rows() < 1) {
            throw new MazeLoadException("editor dimensions must be positive: " + f.cols() + "x" + f.rows());
        }
        List<String> grid = f.grid();
        if (grid == null || grid.isEmpty()) {
            throw new MazeLoadException("editor file has no grid");
        }
        if (grid.size() != f.rows()) {
            throw new MazeLoadException("grid has " + grid.size() + " rows but rows = " + f.rows());
        }
        CellType[][] cells = new CellType[f.rows()][f.cols()];
        for (int y = 0; y < f.rows(); y++) {
            String row = grid.get(y);
            if (row == null || row.length() != f.cols()) {
                throw new MazeLoadException("grid row " + y + " does not have " + f.cols() + " tiles");
            }
            for (int x = 0; x < f.cols(); x++) {
                cells[y][x] = tile(row.charAt(x), x, y);
            }
        }
        Map<Position, Position> pairs = new HashMap<>();
        if (f.portals() != null) {
            for (EditorMazeFile.Portal p : f.portals()) {
                if (p == null) {
                    throw new MazeLoadException("editor file contains an empty portal pair");
                }
                pairs.put(new Position(p.fromX(), p.fromY()), new Position(p.toX(), p.toY()));
            }
        }
        String name = f.title() == null || f.title().isBlank() ? f.mazeId() : f.title();
        return new MazeDefinition(f.mazeId(), name, cells, pairs);
    }

    private static CellType tile(char c, int x, int y) {
        return switch (c) {
            case '#' -> CellType.WALL;
            case '.' -> CellType.FLOOR;
            case 'S' -> CellType.ENTRANCE;
            case 'X' -> CellType.EXIT;
            case 'O' -> CellType.WELL;
            case 'L' -> CellType.LOOPHOLE;
            default -> throw new MazeLoadException("unknown tile '" + c + "' at (" + x + "," + y + ")");
        };
    }
}
