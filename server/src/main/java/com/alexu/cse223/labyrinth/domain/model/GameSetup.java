package com.alexu.cse223.labyrinth.domain.model;

/**
 * The choices that define a game and make it replayable.
 *
 * @param playerName display name of the player
 * @param mazeId     id of the maze in the catalogue
 * @param levelId    id of the difficulty level (decides how enemies move)
 * @param seed       seed of the random source; the same seed replays the same game
 */
public record GameSetup(String playerName, String mazeId, String levelId, long seed) {
}
