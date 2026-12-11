package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import java.util.List;

/** Stepping onto an exit wins the game. The engine then ends the turn without moving enemies or spawning gems. */
public final class ExitEffect implements CellEffect {

    /** {@inheritDoc} */
    @Override
    public CellType appliesTo() {
        return CellType.EXIT;
    }

    /** {@inheritDoc} */
    @Override
    public void apply(GameSession session, List<DomainEvent> events) {
        session.finish(GameStatus.WON);
    }
}
