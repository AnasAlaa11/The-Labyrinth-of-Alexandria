package com.alexu.cse223.labyrinth.api.dto;

/** Public JSON representation of a registered game level. */
public record LevelSummaryResponse(String id, String name, int enemyCount) {
}
