package com.alexu.cse223.labyrinth.domain.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.engine.CellEffectRegistry;
import com.alexu.cse223.labyrinth.domain.engine.CollisionResolver;
import com.alexu.cse223.labyrinth.domain.engine.GameEngine;
import com.alexu.cse223.labyrinth.domain.engine.ProbabilisticGemSpawner;
import com.alexu.cse223.labyrinth.domain.model.Direction;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.Score;
import com.alexu.cse223.labyrinth.support.Fixture;
import com.alexu.cse223.labyrinth.support.RecordingObserver;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class EventsTest {

    @Test
    void everyEventTypeReachesAnObserver() {
        Fixture f = new Fixture(
                TestMazes.of("##########", "#S.1.W.1E#", "##########"),
                new ScriptedRandom().doubles(0.0).ints(0), List.of(),
                new ProbabilisticGemSpawner(new GameConfig(1.0, 3)));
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

    // ---------- full catalogue, ordering, isolation

    private static List<DomainEvent> oneOfEveryEvent() {
        Position a = new Position(1, 1);
        Position b = new Position(2, 1);
        return List.of(
                new GameStarted("g", 0, "omar", "maze", "easy", 7L, a, 3, List.of(b)),
                new HeroMoved("g", 1, a, b),
                new LifeLost("g", 1, LifeLost.WELL, 2, a),
                new GemCollected("g", 2, b, 3, 1),
                new GemSpawned("g", 2, b),
                new TeleportedThroughLoophole("g", 3, a, b),
                new GameEnded("g", 3, GameStatus.WON, new Score(1, 3, 3, Duration.ofSeconds(5))),
                new GameDeleted("g", 3));
    }

    @Test
    void everyEventTypeIncludingGameDeletedReachesEveryObserverInOrder() {
        SimpleEventBus bus = new SimpleEventBus();
        RecordingObserver a = new RecordingObserver();
        RecordingObserver b = new RecordingObserver();
        bus.subscribe(a);
        bus.subscribe(b);
        List<DomainEvent> all = oneOfEveryEvent();
        all.forEach(bus::publish);
        assertEquals(all, a.events);
        assertEquals(all, b.events);
        assertEquals(List.of("GameStarted", "HeroMoved", "LifeLost", "GemCollected", "GemSpawned",
                "TeleportedThroughLoophole", "GameEnded", "GameDeleted"),
                a.events.stream().map(DomainEvent::type).toList());
        assertTrue(a.events.stream().allMatch(e -> e.gameId().equals("g")));
    }

    @Test
    void gameDeletedCarriesGameIdAndTurnAndDescribesItself() {
        DomainEvent e = new GameDeleted("g9", 12);
        assertEquals("g9", e.gameId());
        assertEquals(12, e.turn());
        assertEquals("GameDeleted", e.type());
        assertEquals(List.of("gameId", "turn"), new ArrayList<>(e.describe().keySet()));
    }

    @Test
    void observersAreCalledInRegistrationOrderForEachEvent() {
        SimpleEventBus bus = new SimpleEventBus();
        List<String> calls = new ArrayList<>();
        bus.subscribe(e -> calls.add("first:" + e.turn()));
        bus.subscribe(e -> calls.add("second:" + e.turn()));
        bus.publish(new GameDeleted("g", 1));
        bus.publish(new GameDeleted("g", 2));
        assertEquals(List.of("first:1", "second:1", "first:2", "second:2"), calls);
    }

    @Test
    void subscribingTheSameObserverTwiceDeliversEachEventOnce() {
        SimpleEventBus bus = new SimpleEventBus();
        RecordingObserver o = new RecordingObserver();
        bus.subscribe(o);
        bus.subscribe(o);
        bus.publish(new GameDeleted("g", 0));
        assertEquals(1, o.events.size());
    }

    @Test
    void unsubscribingAnUnknownObserverDoesNothing() {
        SimpleEventBus bus = new SimpleEventBus();
        RecordingObserver o = new RecordingObserver();
        bus.subscribe(o);
        bus.unsubscribe(new RecordingObserver());
        bus.publish(new GameDeleted("g", 0));
        assertEquals(1, o.events.size());
    }

    @Test
    void nullObserverAndNullEventAreRejected() {
        SimpleEventBus bus = new SimpleEventBus();
        assertThrows(NullPointerException.class, () -> bus.subscribe(null));
        assertThrows(NullPointerException.class, () -> bus.publish(null));
    }

    @Test
    void anObserverMayUnsubscribeItselfWhileAnEventIsBeingDelivered() {
        SimpleEventBus bus = new SimpleEventBus();
        RecordingObserver other = new RecordingObserver();
        GameObserver[] once = new GameObserver[1];
        once[0] = e -> bus.unsubscribe(once[0]);
        bus.subscribe(once[0]);
        bus.subscribe(other);
        bus.publish(new GameDeleted("g", 1));
        bus.publish(new GameDeleted("g", 2));
        assertEquals(2, other.events.size());
    }

    @Test
    void aFailingObserverKeepsReceivingLaterEventsAndNeverHidesThemFromOthers() {
        Fixture f = new Fixture(TestMazes.of("######", "#S..E#", "######"), new ScriptedRandom(), List.of());
        RecordingObserver healthy = new RecordingObserver();
        int[] failures = {0};
        f.bus.subscribe(e -> {
            failures[0]++;
            throw new IllegalStateException("broken observer");
        });
        f.bus.subscribe(healthy);
        f.engine.play(f.session, Direction.RIGHT);
        f.engine.play(f.session, Direction.RIGHT);
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(4, healthy.events.size());          // 3 HeroMoved + GameEnded
        assertEquals(4, failures[0]);
        assertEquals(f.observer.events, healthy.events);
        assertEquals(3, f.session.turn());
    }

    @Test
    void gameStartedKeepsItsOwnCopyOfTheExitList() {
        List<Position> exits = new ArrayList<>(List.of(new Position(5, 5)));
        GameStarted e = new GameStarted("g", 0, "p", "m", "easy", 1L, new Position(1, 1), 3, exits);
        exits.add(new Position(6, 6));
        assertEquals(List.of(new Position(5, 5)), e.exits());
        assertThrows(UnsupportedOperationException.class, () -> e.exits().add(new Position(0, 0)));
    }

    @Test
    void theEngineWorksWithAnyEventPublisherNotJustTheSimpleBus() {
        List<DomainEvent> sink = new ArrayList<>();
        EventPublisher custom = new EventPublisher() {
            @Override
            public void subscribe(GameObserver o) {
            }

            @Override
            public void unsubscribe(GameObserver o) {
            }

            @Override
            public void publish(DomainEvent e) {
                sink.add(e);
            }
        };
        GameEngine engine = new GameEngine(CellEffectRegistry.withDefaults(), (s, ev) -> java.util.Optional.empty(),
                new CollisionResolver(), custom, Clock.systemUTC());
        Fixture f = new Fixture(TestMazes.of("#####", "#S.E#", "#####"), new ScriptedRandom(), List.of());
        engine.play(f.session, Direction.RIGHT);
        assertEquals(1, sink.size());
        assertEquals("HeroMoved", sink.get(0).type());
        assertTrue(f.observer.events.isEmpty(), "the fixture's own bus was never used");
    }

    // ---------- event records as values

    @Test
    void eventsAreValueObjectsWithEqualsAndHashCode() {
        List<DomainEvent> first = oneOfEveryEvent();
        List<DomainEvent> second = oneOfEveryEvent();
        assertEquals(first, second);
        for (int i = 0; i < first.size(); i++) {
            assertEquals(first.get(i).hashCode(), second.get(i).hashCode());
        }
        Position a = new Position(1, 1);
        Position b = new Position(2, 1);
        assertNotEquals(new HeroMoved("g", 1, a, b), new HeroMoved("g", 2, a, b));
        assertNotEquals(new HeroMoved("g", 1, a, b), new HeroMoved("h", 1, a, b));
        assertNotEquals(new HeroMoved("g", 1, a, b), new TeleportedThroughLoophole("g", 1, a, b));
    }

    @Test
    void everyEventKeepsTheValuesItWasBuiltWith() {
        Position a = new Position(1, 1);
        Position b = new Position(2, 1);
        GameStarted started = new GameStarted("g", 0, "omar", "maze", "easy", 7L, a, 3, List.of(b));
        assertEquals("omar", started.playerName());
        assertEquals("maze", started.mazeId());
        assertEquals("easy", started.levelId());
        assertEquals(7L, started.seed());
        assertEquals(a, started.hero());
        assertEquals(3, started.lives());
        assertEquals(List.of(b), started.exits());
        GemCollected collected = new GemCollected("g", 4, b, 4, 2);
        assertEquals(b, collected.at());
        assertEquals(4, collected.livesRemaining());
        assertEquals(2, collected.gemsCollected());
        Score score = new Score(1, 3, 3, Duration.ofSeconds(5));
        GameEnded ended = new GameEnded("g", 3, GameStatus.LOST, score);
        assertEquals(GameStatus.LOST, ended.result());
        assertEquals(score, ended.score());
        assertEquals(new Position(2, 1), new TeleportedThroughLoophole("g", 1, a, b).to());
        assertEquals(a, new TeleportedThroughLoophole("g", 1, a, b).from());
    }

    // ---------- subscribing and unsubscribing during delivery

    @Test
    void anObserverSubscribedDuringDeliveryMissesThatEventButHearsTheNext() {
        SimpleEventBus bus = new SimpleEventBus();
        RecordingObserver late = new RecordingObserver();
        bus.subscribe(e -> bus.subscribe(late));
        bus.publish(new GameDeleted("g", 1));
        assertTrue(late.events.isEmpty());
        bus.publish(new GameDeleted("g", 2));
        assertEquals(1, late.events.size());
        assertEquals(2, late.events.get(0).turn());
    }

    @Test
    void anObserverUnsubscribedDuringDeliveryStillHearsTheEventBeingDelivered() {
        SimpleEventBus bus = new SimpleEventBus();
        RecordingObserver victim = new RecordingObserver();
        bus.subscribe(e -> bus.unsubscribe(victim));
        bus.subscribe(victim);
        bus.publish(new GameDeleted("g", 1));
        bus.publish(new GameDeleted("g", 2));
        assertEquals(1, victim.events.size());
    }

    @Test
    void concurrentPublishingAndSubscribingLosesNoEventForAStableObserver() throws InterruptedException {
        SimpleEventBus bus = new SimpleEventBus();
        AtomicInteger stableCount = new AtomicInteger();
        bus.subscribe(e -> stableCount.incrementAndGet());
        int publishers = 4;
        int perPublisher = 500;
        AtomicInteger failures = new AtomicInteger();
        List<Thread> threads = new ArrayList<>();
        for (int t = 0; t < publishers; t++) {
            threads.add(new Thread(() -> {
                try {
                    for (int i = 0; i < perPublisher; i++) {
                        bus.publish(new GameDeleted("g", i));
                    }
                } catch (RuntimeException ex) {
                    failures.incrementAndGet();
                }
            }));
        }
        threads.add(new Thread(() -> {
            try {
                for (int i = 0; i < 500; i++) {
                    GameObserver churn = e -> { };
                    bus.subscribe(churn);
                    bus.unsubscribe(churn);
                }
            } catch (RuntimeException ex) {
                failures.incrementAndGet();
            }
        }));
        threads.forEach(Thread::start);
        for (Thread t : threads) {
            t.join();
        }
        assertEquals(0, failures.get());
        assertEquals(publishers * perPublisher, stableCount.get());
    }

    // ---------- engine integration

    @Test
    void startingTheSameGameAgainRepublishesGameStartedWithTheSameInitialValues() {
        Fixture f = new Fixture(TestMazes.of("#####", "#S.E#", "#####"), new ScriptedRandom(), List.of());
        f.engine.start(f.session);
        f.engine.start(f.session);
        List<GameStarted> started = f.observer.ofType(GameStarted.class);
        assertEquals(2, started.size());
        assertEquals(started.get(0), started.get(1));
        assertEquals(0, started.get(1).turn());
    }

    @Test
    void eventsOfATurnCarryTheValuesOfTheGameState() {
        Fixture f = new Fixture(TestMazes.of("######", "#S..E#", "######"), new ScriptedRandom(), List.of());
        f.session.addGem(new Gem(new Position(2, 1)));
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(List.of(
                new HeroMoved("g1", 1, new Position(1, 1), new Position(2, 1)),
                new GemCollected("g1", 1, new Position(2, 1), 4, 1)), f.observer.events);
    }

    @Test
    void aRejectedMoveAndAFinishedGamePublishNothingAndEachEventIsPublishedOnce() {
        Fixture f = new Fixture(TestMazes.of("####", "#SE#", "####"), new ScriptedRandom(), List.of());
        assertThrows(com.alexu.cse223.labyrinth.domain.model.IllegalMoveException.class,
                () -> f.engine.play(f.session, Direction.UP));
        assertTrue(f.observer.events.isEmpty());
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(List.of("HeroMoved", "GameEnded"), f.observer.events.stream().map(DomainEvent::type).toList());
        assertThrows(com.alexu.cse223.labyrinth.domain.model.GameFinishedException.class,
                () -> f.engine.play(f.session, Direction.LEFT));
        assertEquals(2, f.observer.events.size());
    }

    /**
     * Scope check for {@link GameDeleted}: the tests above publish it straight to the bus, which proves the event
     * type and the bus behaviour only. The engine must never publish it; deleting a game is the job of the
     * session-management component, which does not exist yet.
     */
    @Test
    void theEngineNeverPublishesGameDeletedNotEvenWhenAGameIsWonOrLost() {
        Fixture won = new Fixture(TestMazes.of("####", "#SE#", "####"), new ScriptedRandom(), List.of());
        won.engine.start(won.session);
        won.engine.play(won.session, Direction.RIGHT);
        Fixture lost = new Fixture(TestMazes.of("#####", "#SWE#", "#####"), new ScriptedRandom(), List.of());
        lost.session.hero().loseLife();
        lost.session.hero().loseLife();
        lost.engine.play(lost.session, Direction.RIGHT);
        assertEquals(GameStatus.WON, won.session.status());
        assertEquals(GameStatus.LOST, lost.session.status());
        assertEquals(3, won.observer.events.size());
        assertEquals(3, lost.observer.events.size());
        assertTrue(won.observer.ofType(GameDeleted.class).isEmpty());
        assertTrue(lost.observer.ofType(GameDeleted.class).isEmpty());
    }
}
