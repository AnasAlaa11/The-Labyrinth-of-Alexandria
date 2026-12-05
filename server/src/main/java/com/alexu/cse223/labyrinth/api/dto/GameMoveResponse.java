package com.alexu.cse223.labyrinth.api.dto;

import java.util.List;
import java.util.Map;

public record GameMoveResponse(GameStateResponse state, List<GameEventResponse> events) {

    public GameMoveResponse {
        events = List.copyOf(events);
    }

    public record GameEventResponse(String type, int turn, Map<String, Object> data) {
        public GameEventResponse {
            data = Map.copyOf(data);
        }
    }
}
