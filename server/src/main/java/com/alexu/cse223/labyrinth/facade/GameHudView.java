package com.alexu.cse223.labyrinth.facade;

/** Immutable application-level HUD view mapped from the observer's current projection. */
public record GameHudView(
        String gameId,
        String playerName,
        String levelId,
        String status,
        int lives,
        GameStateView.PositionView position,
        String bearing,
        int gems,
        int turns,
        ScoreView score) {

    /** Current score fields associated with the HUD snapshot. */
    public record ScoreView(int gemsCollected, int turns, int livesRemaining, long elapsedSeconds) {
    }
}
