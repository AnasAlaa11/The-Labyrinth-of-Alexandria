package com.alexu.cse223.labyrinth.support;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.events.GameObserver;
import java.util.ArrayList;
import java.util.List;

/** Test double: an observer that remembers every event it receives. */
public final class RecordingObserver implements GameObserver {

    public final List<DomainEvent> events = new ArrayList<>();

    @Override
    public void onEvent(DomainEvent e) {
        events.add(e);
    }

    public <T extends DomainEvent> List<T> ofType(Class<T> type) {
        return events.stream().filter(type::isInstance).map(type::cast).toList();
    }
}
