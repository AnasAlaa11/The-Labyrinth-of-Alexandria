package com.alexu.cse223.labyrinth.api.dto;

public record StartGameRequest(String playerName, String mazeId, String levelId, Long seed) {
}
