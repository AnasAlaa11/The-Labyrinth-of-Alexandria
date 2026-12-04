package com.alexu.cse223.labyrinth.domain.model;

import java.util.Objects;

/**
 * A collectible lying on a FLOOR cell. Picking it up gives the hero one life (up to the cap).
 *
 * @param position the cell where the gem lies
 */
public record Gem(Position position) {

    /**
     * Creates a gem at a defined maze position.
     *
     * @param position the cell where the gem lies
     * @throws NullPointerException if {@code position} is {@code null}
     */
    public Gem {
        Objects.requireNonNull(position, "position");
    }
}
