package com.alexu.cse223.labyrinth.infrastructure;

import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.domain.model.MazeLoadException;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.port.MazeSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Adapter pattern: makes the old text maze format ({@link LegacyMazeTextReader}, the adaptee) look like a
 * {@link MazeSource}. The translation is real: legacy symbols ({@code *}, {@code I}, {@code O}, {@code P},
 * {@code @}) become {@link CellType}s and the 1-based LOOP coordinates become 0-based {@link Position}s.
 */
public final class LegacyTextMazeAdapter implements MazeSource {

    private final LegacyMazeTextReader reader;
    private final String resource;

    /**
     * Creates an adapter for a classpath text file, using the standard reader.
     *
     * @param resource classpath location, for example {@code "mazes/maze-02.txt"}
     */
    public LegacyTextMazeAdapter(String resource) {
        this(new LegacyMazeTextReader(), resource);
    }

    /**
     * Creates an adapter with a given reader (the adaptee).
     *
     * @param reader   the legacy-format reader
     * @param resource classpath location of the text file
     */
    public LegacyTextMazeAdapter(LegacyMazeTextReader reader, String resource) {
        this.reader = reader;
        this.resource = resource;
    }

    /** {@inheritDoc} */
    @Override
    public String sourceName() {
        return "legacy-text:" + resource;
    }

    /** {@inheritDoc} */
    @Override
    public MazeDefinition load() {
        try (InputStream in = LegacyTextMazeAdapter.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new MazeLoadException("maze file not found on the classpath: " + resource);
            }
            Reader text = new InputStreamReader(in, StandardCharsets.UTF_8);
            return convert(reader.read(text));
        } catch (IOException e) {
            throw new MazeLoadException("cannot read maze file " + resource + ": " + e.getMessage(), e);
        }
    }

    private static MazeDefinition convert(LegacyMazeTextReader.LegacyMaze m) {
        CellType[][] cells = new CellType[m.height()][m.width()];
        for (int y = 0; y < m.height(); y++) {
            for (int x = 0; x < m.width(); x++) {
                cells[y][x] = symbol(m.rows().get(y).charAt(x), x, y);
            }
        }
        Map<Position, Position> pairs = new HashMap<>();
        for (LegacyMazeTextReader.Loop l : m.loops()) {
            pairs.put(new Position(l.col1() - 1, l.row1() - 1), new Position(l.col2() - 1, l.row2() - 1));
        }
        return new MazeDefinition(m.id(), m.name(), cells, pairs);
    }

    private static CellType symbol(char c, int x, int y) {
        return switch (c) {
            case '*' -> CellType.WALL;
            case '.' -> CellType.FLOOR;
            case 'I' -> CellType.ENTRANCE;
            case 'O' -> CellType.EXIT;
            case 'P' -> CellType.WELL;
            case '@' -> CellType.LOOPHOLE;
            default -> throw new MazeLoadException("unknown legacy symbol '" + c + "' at (" + x + "," + y + ")");
        };
    }
}
