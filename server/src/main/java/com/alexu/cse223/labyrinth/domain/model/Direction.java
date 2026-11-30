package com.alexu.cse223.labyrinth.domain.model;

import java.util.Locale;

/** The four orthogonal directions in which the hero (or an enemy) can step. */
public enum Direction {
    /** One row up: y decreases. */
    UP(0, -1),
    /** One row down: y increases. */
    DOWN(0, 1),
    /** One column left: x decreases. */
    LEFT(-1, 0),
    /** One column right: x increases. */
    RIGHT(1, 0);

    private final int dx;
    private final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    /**
     * Horizontal component of the step.
     *
     * @return -1, 0 or 1
     */
    public int dx() {
        return dx;
    }

    /**
     * Vertical component of the step.
     *
     * @return -1, 0 or 1
     */
    public int dy() {
        return dy;
    }

    /**
     * Converts text received from a client into a direction. Case and surrounding spaces are ignored
     * ("up", " Up " and "UP" are all accepted).
     *
     * @param s the text to parse, may be {@code null}
     * @return the matching direction
     * @throws IllegalArgumentException if {@code s} is {@code null} or not one of UP, DOWN, LEFT, RIGHT
     */
    public static Direction parse(String s) {
        if (s == null) {
            throw new IllegalArgumentException("direction is missing");
        }
        try {
            return valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown direction: '" + s + "'", e);
        }
    }
}
