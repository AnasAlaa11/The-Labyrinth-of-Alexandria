package com.alexu.cse223.labyrinth.domain.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.engine.ProbabilisticGemSpawner;
import com.alexu.cse223.labyrinth.domain.model.Direction;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.support.Fixture;
import com.alexu.cse223.labyrinth.support.RecordingObserver;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EventsTest {

    @Test
    void everyEventTypeReachesAnObserver() {
        Fixture f = new Fixture(
                TestMazes.of("##########", "#S.1.W.1E#", "##########"),
                new ScriptedRandom().doubles(0.0).ints(0), List.of(),
                new ProbabilisticGemSpawner(), new GameConfig(1.0, 3));
        f.session.addGem(new Gem(new Position(2, 1)));
        f.engine.start(f.session);
        f.engine.play(f.session, Direction.RIGHT);       // gem collected, then a new gem is spawned
        f.engine.play(f.session, Direction.RIGHT);       // loophole at (3,1) -> (7,1)
        f.engine.play(f.session, Direction.LEFT);        // (6,1)
        f.engine.play(f.session, Direction.LEFT);        // well at (5,1): life lost
        f.session.hero().moveTo(new Position(7, 1));
        f.engine.play(f.session, Direction.RIGHT);       // exit: game ended
        assertEquals(1, f.observer.ofType(GameStarted.class).size());
        assertTrue(f.observer.ofType(HeroMoved.class).size() >= 4);
        assertEquals(1, f.observer.ofType(GemCollected.class).size());
        assertEquals(1, f.observer.ofType(TeleportedThroughLoophole.class).size());
        assertEquals(1, f.observer.ofType(LifeLost.class).size());
        assertEquals(1, f.observer.ofType(GameEnded.class).size());
        assertTrue(f.observer.ofType(GemSpawned.class).size() >= 1);
    }

    @Test
    void eventsAreDeliveredInOrderAndCarryGameIdAndTurn() {
        Fixture f = new Fixture(TestMazes.of("#####", "#S.E#", "#####"), new ScriptedRandom(), List.of());
        f.engine.play(f.session, Direction.RIGHT);
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(List.of("HeroMoved", "HeroMoved", "GameEnded"),
                f.observer.events.stream().map(DomainEvent::type).toList());
        assertEquals(List.of(1, 2, 2), f.observer.events.stream().map(DomainEvent::turn).toList());
        assertTrue(f.observer.events.stream().allMatch(e -> e.gameId().equals("g1")));
    }

    @Test
    void describeListsTheRecordFieldsInOrder() {
        DomainEvent e = new LifeLost("g", 4, LifeLost.WELL, 2, new Position(1, 1));
        assertEquals(List.of("gameId", "turn", "cause", "livesRemaining", "respawn"),
                new ArrayList<>(e.describe().keySet()));
        assertEquals(2, e.describe().get("livesRemaining"));
        assertEquals("LifeLost", e.type());
    }

    @Test
    void busDeliversToAllObserversAndSupportsUnsubscribe() {
        SimpleEventBus bus = new SimpleEventBus();
        RecordingObserver a = new RecordingObserver();
        RecordingObserver b = new RecordingObserver();
        bus.subscribe(a);
        bus.subscribe(b);
        DomainEvent e1 = new GemSpawned("g", 1, new Position(1, 1));
        bus.publish(e1);
        bus.unsubscribe(b);
        bus.publish(new GemSpawned("g", 2, new Position(2, 2)));
        assertEquals(2, a.events.size());
        assertEquals(List.of(e1), b.events);
    }

    @Test
    void aFailingObserverDoesNotStopTheOthersOrTheTurn() {
        Fixture f = new Fixture(TestMazes.of("#####", "#S.E#", "#####"), new ScriptedRandom(), List.of());
        RecordingObserver later = new RecordingObserver();
        f.bus.unsubscribe(f.observer);
        f.bus.subscribe(e -> {
            throw new IllegalStateException("broken observer");
        });
        f.bus.subscribe(later);
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(1, later.events.size());
        assertEquals(1, f.session.turn());
    }

    @Test
    void anObserverAddedLaterNeedsNoChangeToTheEngine() {
        Fixture f = new Fixture(TestMazes.of("#####", "#S.E#", "#####"), new ScriptedRandom(), List.of());
        RecordingObserver extra = new RecordingObserver();
        f.bus.subscribe(extra);
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(f.observer.events, extra.events);
    }
}
