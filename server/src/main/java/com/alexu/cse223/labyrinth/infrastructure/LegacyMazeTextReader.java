package com.alexu.cse223.labyrinth.infrastructure;

import com.alexu.cse223.labyrinth.domain.model.MazeLoadException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Adaptee: reads the old NileFlix-era text maze format. It only understands the text layout and returns the
 * raw {@link LegacyMaze}; turning that into domain types is the job of {@link LegacyTextMazeAdapter}.
 *
 * <pre>
 * LABYRINTH 1          first line: format marker and version
 * ID maze-02
 * NAME The Old Cistern
 * SIZE 12 11           width and height
 * MAP                  then exactly height rows of width symbols
 * ...rows...
 * END
 * LOOP 3 8 8 9         one line per loophole pair: column row column row (1-based!)
 * ; a line starting with ';' is a comment
 * </pre>
 *
 * Legacy symbols: {@code *} wall, {@code .} floor, {@code I} entrance, {@code O} exit, {@code P} pit (well),
 * {@code @} loophole.
 */
public final class LegacyMazeTextReader {

    /**
     * The raw content of a legacy file, still in legacy vocabulary.
     *
     * @param id     the maze id
     * @param name   the maze name
     * @param width  declared width
     * @param height declared height
     * @param rows   the map rows, top row first
     * @param loops  the loophole pairs with 1-based coordinates, as written in the file
     */
    public record LegacyMaze(String id, String name, int width, int height, List<String> rows, List<Loop> loops) {
    }

    /**
     * One LOOP line of a legacy file; coordinates are 1-based (the first column is 1).
     *
     * @param col1 column of the first loophole
     * @param row1 row of the first loophole
     * @param col2 column of the second loophole
     * @param row2 row of the second loophole
     */
    public record Loop(int col1, int row1, int col2, int row2) {
    }

    /**
     * Reads a legacy maze from a character stream.
     *
     * @param reader the stream; it is read to its end but not closed
     * @return the raw maze
     * @throws MazeLoadException if the stream cannot be read or the text breaks the legacy format
     */
    public LegacyMaze read(Reader reader) {
        List<String> lines = new ArrayList<>();
        try {
            BufferedReader br = new BufferedReader(reader);
            String line;
            while ((line = br.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            throw new MazeLoadException("cannot read legacy maze text: " + e.getMessage(), e);
        }
        return parse(lines);
    }

    /**
     * Reads a legacy maze from a string.
     *
     * @param text the whole file content
     * @return the raw maze
     * @throws MazeLoadException if the text breaks the legacy format
     */
    public LegacyMaze parse(String text) {
        return read(new StringReader(text));
    }

    private LegacyMaze parse(List<String> lines) {
        String id = null;
        String name = null;
        int width = -1;
        int height = -1;
        List<String> rows = new ArrayList<>();
        List<Loop> loops = new ArrayList<>();
        boolean headerSeen = false;
        boolean mapSeen = false;
        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i);
            String line = raw.strip();
            int no = i + 1;
            if (line.isEmpty() || line.startsWith(";")) {
                continue;
            }
            if (!headerSeen) {
                if (!line.equals("LABYRINTH 1")) {
                    throw fail(no, "expected the header 'LABYRINTH 1'");
                }
                headerSeen = true;
                continue;
            }
            String[] part = line.split("\\s+", 2);
            switch (part[0]) {
                case "ID" -> id = argument(part, no);
                case "NAME" -> name = argument(part, no);
                case "SIZE" -> {
                    String[] wh = argument(part, no).split("\\s+");
                    if (wh.length != 2) {
                        throw fail(no, "SIZE needs two numbers: width height");
                    }
                    width = number(wh[0], no);
                    height = number(wh[1], no);
                }
                case "MAP" -> {
                    if (width < 1 || height < 1) {
                        throw fail(no, "MAP comes before SIZE");
                    }
                    i = readMap(lines, i + 1, width, height, rows);
                    mapSeen = true;
                }
                case "LOOP" -> {
                    String[] n = argument(part, no).split("\\s+");
                    if (n.length != 4) {
                        throw fail(no, "LOOP needs four numbers: column row column row");
                    }
                    loops.add(new Loop(number(n[0], no), number(n[1], no), number(n[2], no), number(n[3], no)));
                }
                default -> throw fail(no, "unknown directive '" + part[0] + "'");
            }
        }
        if (!headerSeen) {
            throw new MazeLoadException("legacy maze text is empty or has no 'LABYRINTH 1' header");
        }
        if (id == null) {
            throw new MazeLoadException("legacy maze has no ID line");
        }
        if (!mapSeen) {
            throw new MazeLoadException("legacy maze has no MAP section");
        }
        return new LegacyMaze(id, name == null ? id : name, width, height, List.copyOf(rows), List.copyOf(loops));
    }

    private int readMap(List<String> lines, int from, int width, int height, List<String> rows) {
        int i = from;
        while (i < lines.size() && !lines.get(i).strip().equals("END")) {
            String row = lines.get(i).strip();
            if (row.length() != width) {
                throw fail(i + 1, "map row has " + row.length() + " symbols, SIZE says " + width);
            }
            rows.add(row);
            i++;
        }
        if (i >= lines.size()) {
            throw new MazeLoadException("legacy maze: MAP section is not closed by END");
        }
        if (rows.size() != height) {
            throw fail(i + 1, "map has " + rows.size() + " rows, SIZE says " + height);
        }
        return i;
    }

    private static String argument(String[] part, int no) {
        if (part.length < 2 || part[1].isBlank()) {
            throw fail(no, part[0] + " needs a value");
        }
        return part[1].strip();
    }

    private static int number(String s, int no) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw fail(no, "'" + s + "' is not a number");
        }
    }

    private static MazeLoadException fail(int line, String why) {
        return new MazeLoadException("legacy maze, line " + line + ": " + why);
    }
}
