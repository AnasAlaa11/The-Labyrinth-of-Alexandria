package com.alexu.cse223.labyrinth.facade;

/**
 * Immutable application view of one registered difficulty level.
 *
 * @param id stable level identifier used when starting a game
 * @param displayName human-readable level name
 * @param enemyCount configured number of enemies for the level
 */
public record LevelSummary(String id, String displayName, int enemyCount) {
}
