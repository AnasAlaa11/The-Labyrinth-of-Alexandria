package com.alexu.cse223.labyrinth.facade;

public record GameHudView(String gameId, String playerName, String status, ScoreView score) {

    public record ScoreView(int gemsCollected, int turns, int livesRemaining, long elapsedSeconds) {
    }
}
