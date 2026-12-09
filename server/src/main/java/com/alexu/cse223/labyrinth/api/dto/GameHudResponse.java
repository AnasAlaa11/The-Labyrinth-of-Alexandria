package com.alexu.cse223.labyrinth.api.dto;

/** Public JSON representation of the latest event-fed HUD projection. */
public record GameHudResponse(
        String gameId,
        String playerName,
        String levelId,
        String status,
        int lives,
        GameStateResponse.PositionResponse position,
        String bearing,
        int gems,
        int turns,
        ScoreResponse score) {

    /** Public score fields included with a HUD response. */
    public record ScoreResponse(int gemsCollected, int turns, int livesRemaining, long elapsedSeconds) {
    }
}
