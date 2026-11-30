package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.events.LifeLost;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import java.util.List;

/** Applies the contact rule: hero and enemy on the same cell cost the hero one life, whoever walked into whom. */
public final class CollisionResolver {

    /**
     * Checks whether an enemy stands on the hero's cell and, if so, makes the hero lose a life.
     * Because enemies can never stand on the entrance, the respawn cannot cause a second contact.
     *
     * @param session the game
     * @param events  list to which a {@code LifeLost} event is appended on contact
     * @return {@code true} if a contact happened
     */
    public boolean resolveContact(GameSession session, List<DomainEvent> events) {
        if (session.enemyAt(session.hero().position()).isPresent()) {
            LifeLoss.apply(session, LifeLost.ENEMY_CONTACT, events);
            return true;
        }
        return false;
    }
}
