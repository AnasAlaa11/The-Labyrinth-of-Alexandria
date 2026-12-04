package com.alexu.cse223.labyrinth.domain.model;

import java.util.Objects;

/**
 * The choices that define a game and make it replayable.
 *
 * @param playerName display name of the player
 * @param mazeId     id of the maze in the catalogue
 * @param levelId    id of the difficulty level (decides how enemies move)
 * @param seed       seed of the random source; the same seed replays the same game
 */
public record GameSetup(String playerName, String mazeId, String levelId, long seed) {

    /**
     * Creates the immutable choices for one game. The supplied seed must be the actual seed used to create
     * that session's random stream, including when the original request omitted a seed.
     *
     * @param playerName the player's non-blank display name
     * @param mazeId the selected maze identifier
     * @param levelId the selected level identifier
     * @param seed the resolved random seed
     * @throws NullPointerException if any identifier is {@code null}
     * @throws IllegalArgumentException if any identifier is blank
     */
    public GameSetup {
        requireText(playerName, "playerName");
        requireText(mazeId, "mazeId");
        requireText(levelId, "levelId");
    }

    private static void requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
