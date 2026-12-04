package com.alexu.cse223.labyrinth.infrastructure;

import java.util.List;

/**
 * Adaptee: the shape of a maze file written by the level editor (JSON). It is a plain data holder in the
 * editor's own vocabulary and knows nothing about the domain. Tiles are one character each:
 * {@code #} wall, {@code .} floor, {@code S} start, {@code X} exit, {@code O} well, {@code L} loophole.
 * Coordinates are 0-based. {@link JsonMazeAdapter} translates this into a {@code MazeDefinition}.
 *
 * @param mazeId  id the editor gave the maze
 * @param title   display title
 * @param cols    number of columns (width)
 * @param rows    number of rows (height)
 * @param grid    one string per row, top row first
 * @param portals the loophole pairs, one entry per pair
 */
public record EditorMazeFile(String mazeId, String title, int cols, int rows, List<String> grid,
                             List<Portal> portals) {

    /**
     * One loophole pair in the editor file.
     *
     * @param fromX column of the first loophole
     * @param fromY row of the first loophole
     * @param toX   column of the second loophole
     * @param toY   row of the second loophole
     */
    public record Portal(int fromX, int fromY, int toX, int toY) {
    }
}
