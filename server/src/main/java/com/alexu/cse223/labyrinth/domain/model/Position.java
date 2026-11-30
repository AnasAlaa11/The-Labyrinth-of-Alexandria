package com.alexu.cse223.labyrinth.domain.model;

/**
 * An immutable (x, y) coordinate on the maze grid. {@code x} is the column and {@code y} the row;
 * (0, 0) is the top-left cell and {@code y} grows downwards. Equality is by value, so it works as a map key.
 *
 * @param x column index (0-based)
 * @param y row index (0-based)
 */
public record Position(int x, int y) {

    /**
     * Returns the position one step away in the given direction. The result is NOT checked against any
     * maze: it may lie outside the grid.
     *
     * @param d the direction of the step, must not be {@code null}
     * @return a new position, one cell away from this one
     */
    public Position translate(Direction d) {
        return new Position(x + d.dx(), y + d.dy());
    }

    /**
     * Manhattan (taxicab) distance to another position: |dx| + |dy|.
     *
     * @param o the other position, must not be {@code null}
     * @return the number of orthogonal steps between the two positions, ignoring walls
     */
    public int manhattan(Position o) {
        return Math.abs(x - o.x) + Math.abs(y - o.y);
    }
}
