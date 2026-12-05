package com.alexu.cse223.labyrinth.facade;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record GameEventView(String type, int turn, Map<String, Object> data) {

    public GameEventView {
        data = Collections.unmodifiableMap(new LinkedHashMap<>(data));
    }
}
