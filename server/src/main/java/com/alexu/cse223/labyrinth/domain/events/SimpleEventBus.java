package com.alexu.cse223.labyrinth.domain.events;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Default {@link EventPublisher}: keeps observers in registration order and calls them one by one.
 * An observer that throws is logged and skipped, so one faulty observer cannot abort a turn whose state has
 * already changed (decision D-31).
 */
public final class SimpleEventBus implements EventPublisher {

    private static final System.Logger LOG = System.getLogger(SimpleEventBus.class.getName());

    private final List<GameObserver> observers = new CopyOnWriteArrayList<>();

    @Override
    public void subscribe(GameObserver o) {
        observers.add(o);
    }

    @Override
    public void unsubscribe(GameObserver o) {
        observers.remove(o);
    }

    @Override
    public void publish(DomainEvent e) {
        for (GameObserver o : observers) {
            try {
                o.onEvent(e);
            } catch (RuntimeException ex) {
                LOG.log(System.Logger.Level.WARNING, "observer failed on " + e.type(), ex);
            }
        }
    }
}
