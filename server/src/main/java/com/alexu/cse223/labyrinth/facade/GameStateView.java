package com.alexu.cse223.labyrinth.facade;

import java.util.List;

public record GameStateView(
        String id,
        String playerName,
        String levelId,
        long seed,
        String status,
        int turn,
        HeroView hero,
        List<EnemyView> enemies,
        List<PositionView> gems,
        MazeView maze) {

    public record HeroView(int x, int y, int lives, int gemsCollected) {
    }

    public record EnemyView(int id, PositionView position) {
    }

    public record PositionView(int x, int y) {
    }

    public record MazeView(String id, String name, int width, int height, List<List<String>> tiles) {
    }
}
