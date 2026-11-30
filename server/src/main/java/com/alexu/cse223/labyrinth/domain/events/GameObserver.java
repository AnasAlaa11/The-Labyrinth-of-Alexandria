package com.alexu.cse223.labyrinth.domain.events;

/** Observer: anything that wants to hear about domain events (HUD projection, event log, achievements...). */
@FunctionalInterface
public interface GameObserver {

    /**
     * Called once for every published event, in the order the events happened.
     *
     * @param e the event; never {@code null}
     */
    void onEvent(DomainEvent e);
}
