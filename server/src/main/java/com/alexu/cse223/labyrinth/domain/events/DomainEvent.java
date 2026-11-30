package com.alexu.cse223.labyrinth.domain.events;

import java.lang.reflect.RecordComponent;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An immutable fact about something that happened in a game. The engine publishes events; it never knows who
 * listens (Observer pattern). All events are records, so they compare by value, which tests rely on.
 */
public interface DomainEvent {

    /**
     * Id of the game the event belongs to.
     *
     * @return the game id
     */
    String gameId();

    /**
     * Turn in which the event happened (0 for events before the first move).
     *
     * @return the turn number
     */
    int turn();

    /**
     * Short name of the event kind, used by clients to tell events apart.
     *
     * @return the simple class name, e.g. {@code "LifeLost"}
     */
    default String type() {
        return getClass().getSimpleName();
    }

    /**
     * The event's data as an ordered name/value map (one entry per record component), handy for logging
     * and for turning an event into JSON without the domain knowing about JSON.
     *
     * @return a new map in record-component order
     */
    default Map<String, Object> describe() {
        Map<String, Object> m = new LinkedHashMap<>();
        for (RecordComponent c : getClass().getRecordComponents()) {
            try {
                m.put(c.getName(), c.getAccessor().invoke(this));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("cannot read event field " + c.getName(), e);
            }
        }
        return m;
    }
}
