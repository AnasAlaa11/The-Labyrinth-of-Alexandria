package com.alexu.cse223.labyrinth.domain.model;

import java.util.Map;

/**
 * Raw, not yet validated maze data, as produced by a maze source (shipped file, editor JSON, legacy text...).
 * Turn it into a playable {@link Maze} with {@link Maze#of(MazeDefinition)}.
 *
 * @param id            catalogue id of the maze
 * @param name          human-readable name
 * @param cells         grid indexed {@code cells[y][x]}; every row must have the same length
 * @param loopholePairs one entry per loophole pair (a maps to b); the reverse direction is implied
 */
public record MazeDefinition(String id, String name, CellType[][] cells, Map<Position, Position> loopholePairs) {
}
