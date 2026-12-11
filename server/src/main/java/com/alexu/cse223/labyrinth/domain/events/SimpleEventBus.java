package com.alexu.cse223.labyrinth.domain.events;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Default {@link EventPublisher}: keeps observers in registration order and calls them one by one.
 * An observer that throws is logged and skipped, so one faulty observer cannot abort a turn whose state has
 * already changed (decision D-31). Subscribing the same observer twice has no effect, so it never hears an
 * event twice.
 */
public final class SimpleEventBus implements EventPublisher {

    private static final System.Logger LOG = System.getLogger(SimpleEventBus.class.getName());

    private final CopyOnWriteArrayList<GameObserver> observers = new CopyOnWriteArrayList<>();

    /** {@inheritDoc} */
    @Override
    public void subscribe(GameObserver o) {
        observers.addIfAbsent(Objects.requireNonNull(o, "observer"));
    }

    /** {@inheritDoc} */
    @Override
    public void unsubscribe(GameObserver o) {
        observers.remove(o);
    }

    /** {@inheritDoc} */
    @Override
    public void publish(DomainEvent e) {
        Objects.requireNonNull(e, "event");
        for (GameObserver o : observers) {
            try {
                o.onEvent(e);
            } catch (RuntimeException ex) {
                LOG.log(System.Logger.Level.WARNING, "observer failed on " + e.type(), ex);
            }
        }
    }
}
