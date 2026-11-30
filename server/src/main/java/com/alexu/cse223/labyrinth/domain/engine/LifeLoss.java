package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.events.LifeLost;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import java.util.List;

/** The one place that implements "lose a life, go back to the entrance, and lose the game at 0 lives". */
public final class LifeLoss {

    private LifeLoss() {
    }

    /**
     * Takes one life from the hero, returns the hero to the entrance (also when it was the last life), records a
     * {@link LifeLost} event and finishes the game as LOST when no lives are left.
     *
     * @param session the game
     * @param cause   {@link LifeLost#WELL} or {@link LifeLost#ENEMY_CONTACT}
     * @param events  list to which the event is appended
     */
    public static void apply(GameSession session, String cause, List<DomainEvent> events) {
        int left = session.hero().loseLife();
        session.hero().returnTo(session.maze().entrance());
        events.add(new LifeLost(session.id(), session.turn(), cause, left, session.maze().entrance()));
        if (left == 0) {
            session.finish(GameStatus.LOST);
        }
    }
}
