package com.alexu.cse223.labyrinth.infrastructure;

import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.port.MazeSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Deterministic procedural maze source offering several visibly different layouts.
 *
 * <p>The generator uses its own seeded {@link Random}; it never calls {@code Math.random()}.
 * Each generated layout is converted to the same {@link MazeDefinition} consumed by file
 * adapters, so the catalogue applies the usual size, structure and reachability validation.</p>
 */
public final class PatternMazeSource implements MazeSource {

    /** Supported generation algorithms/layout styles. */
    public enum Pattern {
        DEPTH_FIRST, RANDOMIZED_PRIM, ROOMS
    }

    private static final int WIDTH = 15;
    private static final int HEIGHT = 15;

    private final String id;
    private final String name;
    private final Pattern pattern;
    private final long seed;

    /**
     * Creates a reproducible generated maze source.
     *
     * @param id unique catalogue id
     * @param name display name
     * @param pattern layout algorithm
     * @param seed fixed generation seed
     */
    public PatternMazeSource(String id, String name, Pattern pattern, long seed) {
        this.id = id;
        this.name = name;
        this.pattern = pattern;
        this.seed = seed;
    }

    /** {@inheritDoc} */
    @Override
    public String sourceName() {
        return "generated:" + id + ":" + pattern;
    }

    /** {@inheritDoc} */
    @Override
    public MazeDefinition load() {
        CellType[][] cells = new CellType[HEIGHT][WIDTH];
        for (CellType[] row : cells) {
            Arrays.fill(row, CellType.WALL);
        }

        Random random = new Random(seed);
        switch (pattern) {
            case DEPTH_FIRST -> generateDepthFirst(cells, random);
            case RANDOMIZED_PRIM -> generatePrim(cells, random);
            case ROOMS -> generateRooms(cells);
        }

        cells[1][1] = CellType.ENTRANCE;
        cells[HEIGHT - 2][WIDTH - 2] = CellType.EXIT;
        return new MazeDefinition(id, name, cells, Map.of());
    }

    private static void generateDepthFirst(CellType[][] cells, Random random) {
        List<Position> stack = new ArrayList<>();
        Position start = new Position(1, 1);
        cells[start.y()][start.x()] = CellType.FLOOR;
        stack.add(start);

        while (!stack.isEmpty()) {
            Position current = stack.get(stack.size() - 1);
            List<Position> candidates = unvisitedTwoStepNeighbours(cells, current);
            if (candidates.isEmpty()) {
                stack.remove(stack.size() - 1);
                continue;
            }
            Position next = candidates.get(random.nextInt(candidates.size()));
            cells[(current.y() + next.y()) / 2][(current.x() + next.x()) / 2] = CellType.FLOOR;
            cells[next.y()][next.x()] = CellType.FLOOR;
            stack.add(next);
        }
    }

    private static void generatePrim(CellType[][] cells, Random random) {
        Position start = new Position(1, 1);
        cells[start.y()][start.x()] = CellType.FLOOR;
        List<Edge> frontier = new ArrayList<>();
        addFrontier(cells, start, frontier);

        while (!frontier.isEmpty()) {
            Edge edge = frontier.remove(random.nextInt(frontier.size()));
            Position destination = edge.destination();
            if (cells[destination.y()][destination.x()] != CellType.WALL) {
                continue;
            }
            cells[(edge.from().y() + destination.y()) / 2]
                    [(edge.from().x() + destination.x()) / 2] = CellType.FLOOR;
            cells[destination.y()][destination.x()] = CellType.FLOOR;
            addFrontier(cells, destination, frontier);
        }
    }

    private static void addFrontier(CellType[][] cells, Position from, List<Edge> frontier) {
        for (Position next : twoStepNeighbours(cells, from)) {
            if (cells[next.y()][next.x()] == CellType.WALL) {
                frontier.add(new Edge(from, next));
            }
        }
    }

    private static List<Position> unvisitedTwoStepNeighbours(CellType[][] cells, Position from) {
        return twoStepNeighbours(cells, from).stream()
                .filter(p -> cells[p.y()][p.x()] == CellType.WALL)
                .toList();
    }

    private static List<Position> twoStepNeighbours(CellType[][] cells, Position from) {
        List<Position> result = new ArrayList<>(4);
        int[][] offsets = {{0, -2}, {0, 2}, {-2, 0}, {2, 0}};
        for (int[] offset : offsets) {
            int x = from.x() + offset[0];
            int y = from.y() + offset[1];
            if (x > 0 && x < WIDTH - 1 && y > 0 && y < HEIGHT - 1) {
                result.add(new Position(x, y));
            }
        }
        return result;
    }

    private static void generateRooms(CellType[][] cells) {
        for (int y = 1; y < HEIGHT - 1; y++) {
            for (int x = 1; x < WIDTH - 1; x++) {
                cells[y][x] = CellType.FLOOR;
            }
        }
        // Horizontal walls divide the interior into rooms; multiple doors keep every room connected.
        for (int x = 1; x < WIDTH - 1; x++) {
            cells[4][x] = CellType.WALL;
            cells[8][x] = CellType.WALL;
        }
        for (int x : new int[]{3, 7, 11}) {
            cells[4][x] = CellType.FLOOR;
        }
        for (int x : new int[]{5, 9, 13}) {
            cells[8][x] = CellType.FLOOR;
        }
    }

    private record Edge(Position from, Position destination) {
    }
}
