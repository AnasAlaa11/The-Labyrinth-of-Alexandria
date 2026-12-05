package com.alexu.cse223.labyrinth.api.dto;

public record GameHudResponse(String gameId, String playerName, String status, ScoreResponse score) {

    public record ScoreResponse(int gemsCollected, int turns, int livesRemaining, long elapsedSeconds) {
    }
}
