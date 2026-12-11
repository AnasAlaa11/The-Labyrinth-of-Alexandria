package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.events.TeleportedThroughLoophole;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.Position;
import java.util.List;

/**
 * A loophole moves the hero to its partner without losing a life. The partner's effect is NOT applied: effects
 * run once per hero move, on the cell stepped on, so arriving never re-triggers the pair (decision D-16).
 * Stepping onto the loophole again from a neighbouring cell triggers it again.
 */
public final class LoopholeEffect implements CellEffect {

    /** {@inheritDoc} */
    @Override
    public CellType appliesTo() {
        return CellType.LOOPHOLE;
    }

    /** {@inheritDoc} */
    @Override
    public void apply(GameSession session, List<DomainEvent> events) {
        Position from = session.hero().position();
        session.maze().partnerOf(from).ifPresent(to -> {
            session.hero().moveTo(to);
            events.add(new TeleportedThroughLoophole(session.id(), session.turn(), from, to));
        });
    }
}
