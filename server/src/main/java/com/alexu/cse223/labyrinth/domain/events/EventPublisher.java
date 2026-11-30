package com.alexu.cse223.labyrinth.domain.events;

/** Subject side of the Observer pattern. The engine depends on this interface only, never on a concrete observer. */
public interface EventPublisher {

    /**
     * Registers an observer. It receives every event published from now on.
     *
     * @param o the observer, must not be {@code null}
     */
    void subscribe(GameObserver o);

    /**
     * Removes an observer. Does nothing if it was not registered.
     *
     * @param o the observer to remove
     */
    void unsubscribe(GameObserver o);

    /**
     * Delivers an event to all registered observers.
     *
     * @param e the event, must not be {@code null}
     */
    void publish(DomainEvent e);
}
