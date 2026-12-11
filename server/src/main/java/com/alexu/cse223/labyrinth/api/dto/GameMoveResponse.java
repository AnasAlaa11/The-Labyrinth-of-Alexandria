package com.alexu.cse223.labyrinth.api.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record GameMoveResponse(GameStateResponse state, List<GameEventResponse> events) {

    public GameMoveResponse {
        events = List.copyOf(events);
    }

    public record GameEventResponse(String type, int turn, Map<String, Object> data) {
        public GameEventResponse {
            // Keep the order produced by the facade (Map.copyOf would shuffle the JSON keys).
            data = Collections.unmodifiableMap(new LinkedHashMap<>(data));
        }
    }
}
