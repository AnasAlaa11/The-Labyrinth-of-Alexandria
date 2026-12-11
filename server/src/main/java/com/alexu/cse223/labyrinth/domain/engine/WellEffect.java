package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.events.LifeLost;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import java.util.List;

/** A well costs the hero one life and sends it back to the entrance. */
public final class WellEffect implements CellEffect {

    /** {@inheritDoc} */
    @Override
    public CellType appliesTo() {
        return CellType.WELL;
    }

    /** {@inheritDoc} */
    @Override
    public void apply(GameSession session, List<DomainEvent> events) {
        LifeLoss.apply(session, LifeLost.WELL, events);
    }
}
