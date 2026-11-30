package com.alexu.cse223.labyrinth.domain.model;

/**
 * A collectible lying on a FLOOR cell. Picking it up gives the hero one life (up to the cap).
 *
 * @param position the cell where the gem lies
 */
public record Gem(Position position) {
}
