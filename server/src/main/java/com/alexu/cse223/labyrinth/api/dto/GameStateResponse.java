package com.alexu.cse223.labyrinth.api.dto;

import java.util.List;

public record GameStateResponse(
        String gameId,
        String playerName,
        String levelId,
        long seed,
        String status,
        int turn,
        HeroResponse hero,
        List<EnemyResponse> enemies,
        List<PositionResponse> gems,
        MazeResponse maze) {

    public record HeroResponse(int x, int y, int lives, int gemsCollected) {
    }

    public record EnemyResponse(int id, PositionResponse position) {
    }

    public record PositionResponse(int x, int y) {
    }

    public record MazeResponse(String id, String name, int width, int height, List<List<String>> tiles) {
    }
}
