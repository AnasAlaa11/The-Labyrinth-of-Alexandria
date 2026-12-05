package com.alexu.cse223.labyrinth.facade;

import java.util.List;

public record GameMoveView(GameStateView state, List<GameEventView> events) {

    public GameMoveView {
        events = List.copyOf(events);
    }
}
