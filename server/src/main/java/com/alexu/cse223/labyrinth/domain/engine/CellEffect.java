package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import java.util.List;

/** What happens to the hero when it steps onto a cell of one particular type. One implementation per effect. */
public interface CellEffect {

    /**
     * The cell type this effect belongs to.
     *
     * @return the type that triggers the effect
     */
    CellType appliesTo();

    /**
     * Applies the effect to the game. Called once per accepted hero move, for the cell the hero stepped on.
     *
     * @param session the game to change
     * @param events  list to which the effect appends the events it caused
     */
    void apply(GameSession session, List<DomainEvent> events);
}
