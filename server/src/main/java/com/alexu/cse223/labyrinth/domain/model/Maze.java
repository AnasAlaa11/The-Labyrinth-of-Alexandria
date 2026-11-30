package com.alexu.cse223.labyrinth.domain.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * An immutable rectangular maze. It is shared between games: everything that changes during a game
 * (hero, enemies, gems) lives in {@link GameSession}, never here (decision D-18).
 */
public final class Maze {

    private final String id;
    private final String name;
    private final CellType[][] cells;
    private final int width;
    private final int height;
    private final Position entrance;
    private final List<Position> exits;
    private final Map<Position, Position> partners;

    private Maze(String id, String name, CellType[][] cells, Position entrance,
                 List<Position> exits, Map<Position, Position> partners) {
        this.id = id;
        this.name = name;
        this.cells = cells;
        this.height = cells.length;
        this.width = cells[0].length;
        this.entrance = entrance;
        this.exits = List.copyOf(exits);
        this.partners = Map.copyOf(partners);
    }

    /**
     * Builds a maze from raw data after checking that it is structurally usable: a non-empty rectangular
     * grid, exactly one ENTRANCE, at least one EXIT and every LOOPHOLE cell in exactly one pair.
     * The size limits (8 to 40) and exit reachability are checked by the MazeValidator.
     *
     * @param def the raw definition, must not be {@code null}
     * @return an immutable maze (the grid is copied, so later changes to {@code def} have no effect)
     * @throws InvalidMazeException if any structural rule is broken
     */
    public static Maze of(MazeDefinition def) {
        CellType[][] src = def.cells();
        if (src == null || src.length == 0 || src[0] == null || src[0].length == 0) {
            throw new InvalidMazeException("maze has no cells");
        }
        int w = src[0].length;
        CellType[][] copy = new CellType[src.length][w];
        Position entrance = null;
        List<Position> exits = new ArrayList<>();
        for (int y = 0; y < src.length; y++) {
            if (src[y] == null || src[y].length != w) {
                throw new InvalidMazeException("maze is not rectangular (row " + y + ")");
            }
            for (int x = 0; x < w; x++) {
                CellType t = src[y][x];
                if (t == null) {
                    throw new InvalidMazeException("cell (" + x + "," + y + ") has no type");
                }
                copy[y][x] = t;
                if (t == CellType.ENTRANCE) {
                    if (entrance != null) {
                        throw new InvalidMazeException("maze has more than one ENTRANCE");
                    }
                    entrance = new Position(x, y);
                } else if (t == CellType.EXIT) {
                    exits.add(new Position(x, y));
                }
            }
        }
        if (entrance == null) {
            throw new InvalidMazeException("maze has no ENTRANCE");
        }
        if (exits.isEmpty()) {
            throw new InvalidMazeException("maze has no EXIT");
        }
        Map<Position, Position> partners = new HashMap<>();
        Map<Position, Position> given = def.loopholePairs() == null ? Map.of() : def.loopholePairs();
        for (Map.Entry<Position, Position> e : given.entrySet()) {
            Position a = e.getKey();
            Position b = e.getValue();
            if (a.equals(b)) {
                throw new InvalidMazeException("loophole " + a + " is paired with itself");
            }
            checkLoophole(copy, a);
            checkLoophole(copy, b);
            if (partners.containsKey(a) || partners.containsKey(b)) {
                throw new InvalidMazeException("a loophole belongs to more than one pair: " + a + " / " + b);
            }
            partners.put(a, b);
            partners.put(b, a);
        }
        for (int y = 0; y < copy.length; y++) {
            for (int x = 0; x < w; x++) {
                if (copy[y][x] == CellType.LOOPHOLE && !partners.containsKey(new Position(x, y))) {
                    throw new InvalidMazeException("loophole (" + x + "," + y + ") has no partner");
                }
            }
        }
        return new Maze(def.id(), def.name(), copy, entrance, exits, partners);
    }

    private static void checkLoophole(CellType[][] cells, Position p) {
        if (p.y() < 0 || p.y() >= cells.length || p.x() < 0 || p.x() >= cells[0].length
                || cells[p.y()][p.x()] != CellType.LOOPHOLE) {
            throw new InvalidMazeException("loophole pair points to a cell that is not a LOOPHOLE: " + p);
        }
    }

    /**
     * Catalogue id of this maze.
     *
     * @return the id
     */
    public String id() {
        return id;
    }

    /**
     * Human-readable name.
     *
     * @return the name
     */
    public String name() {
        return name;
    }

    /**
     * Number of columns.
     *
     * @return the width in cells
     */
    public int width() {
        return width;
    }

    /**
     * Number of rows.
     *
     * @return the height in cells
     */
    public int height() {
        return height;
    }

    /**
     * Tells whether a position lies on the grid.
     *
     * @param p the position to test
     * @return {@code true} if 0 &lt;= x &lt; width and 0 &lt;= y &lt; height
     */
    public boolean inBounds(Position p) {
        return p.x() >= 0 && p.x() < width && p.y() >= 0 && p.y() < height;
    }

    /**
     * Type of the cell at a position.
     *
     * @param p a position that must be inside the grid
     * @return the cell type
     * @throws IllegalArgumentException if {@code p} is outside the grid
     */
    public CellType typeAt(Position p) {
        if (!inBounds(p)) {
            throw new IllegalArgumentException("position outside the maze: " + p);
        }
        return cells[p.y()][p.x()];
    }

    /**
     * The one ENTRANCE cell: where the hero starts and respawns.
     *
     * @return the entrance position
     */
    public Position entrance() {
        return entrance;
    }

    /**
     * All EXIT cells in row-major order (top row first, left to right).
     *
     * @return an unmodifiable list with at least one position
     */
    public List<Position> exits() {
        return exits;
    }

    /**
     * The loophole paired with the given cell.
     *
     * @param p any position (it need not be a loophole)
     * @return the partner position, or empty if {@code p} is not a loophole
     */
    public Optional<Position> partnerOf(Position p) {
        return Optional.ofNullable(partners.get(p));
    }

    /**
     * The orthogonal neighbours of a cell that lie on the grid, whatever their type. The order is always
     * UP, DOWN, LEFT, RIGHT, so behaviour driven by a seeded random source is reproducible.
     *
     * @param p the centre cell
     * @return a new list with 2 to 4 positions
     */
    public List<Position> neighbors(Position p) {
        List<Position> result = new ArrayList<>(4);
        for (Direction d : Direction.values()) {
            Position n = p.translate(d);
            if (inBounds(n)) {
                result.add(n);
            }
        }
        return result;
    }
}
