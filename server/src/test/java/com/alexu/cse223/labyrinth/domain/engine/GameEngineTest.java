package com.alexu.cse223.labyrinth.domain.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.events.GameEnded;
import com.alexu.cse223.labyrinth.domain.events.GameStarted;
import com.alexu.cse223.labyrinth.domain.events.GemCollected;
import com.alexu.cse223.labyrinth.domain.events.GemSpawned;
import com.alexu.cse223.labyrinth.domain.events.HeroMoved;
import com.alexu.cse223.labyrinth.domain.events.LifeLost;
import com.alexu.cse223.labyrinth.domain.events.TeleportedThroughLoophole;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.Direction;
import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.IllegalMoveException;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.infrastructure.SeededRandomSource;
import com.alexu.cse223.labyrinth.domain.strategy.RandomWalkStrategy;
import com.alexu.cse223.labyrinth.support.FixedStrategy;
import com.alexu.cse223.labyrinth.support.Fixture;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class GameEngineTest {

    private static final String[] CORRIDOR = {
            "########",
            "#S....E#",
            "########"};

    private Fixture corridor(List<Enemy> enemies) {
        return new Fixture(TestMazes.of(CORRIDOR), new ScriptedRandom(), enemies);
    }

    // ---------- legal and illegal moves

    @Test
    void legalMoveMovesHeroCountsTheTurnAndPublishesHeroMoved() {
        Fixture f = corridor(List.of());
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(new Position(2, 1), f.session.hero().position());
        assertEquals(1, f.session.turn());
        assertEquals(GameStatus.IN_PROGRESS, r.status());
        assertEquals(List.of(new HeroMoved("g1", 1, new Position(1, 1), new Position(2, 1))), r.events());
        assertEquals(r.events(), f.observer.events);
    }

    @Test
    void moveIntoWallIsRejectedWithoutAnyChange() {
        ScriptedRandom random = new ScriptedRandom();
        FixedStrategy strategy = new FixedStrategy();
        Fixture f = new Fixture(TestMazes.of(CORRIDOR), random,
                List.of(new Enemy(1, new Position(3, 1), strategy)));
        assertThrows(IllegalMoveException.class, () -> f.engine.play(f.session, Direction.UP));
        assertEquals(new Position(1, 1), f.session.hero().position());
        assertEquals(0, f.session.turn());
        assertEquals(0, random.draws);
        assertEquals(0, strategy.calls);
        assertTrue(f.observer.events.isEmpty());
    }

    @Test
    void moveOffTheGridIsRejected() {
        Fixture f = new Fixture(TestMazes.of("S.E", "...", "..."), new ScriptedRandom(), List.of());
        assertThrows(IllegalMoveException.class, () -> f.engine.play(f.session, Direction.LEFT));
        assertThrows(IllegalMoveException.class, () -> f.engine.play(f.session, Direction.UP));
        assertEquals(0, f.session.turn());
    }

    // ---------- life loss

    @Test
    void wellCostsALifeAndReturnsHeroToTheEntrance() {
        Fixture f = new Fixture(TestMazes.of("#####", "#SWE#", "#####"), new ScriptedRandom(), List.of());
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(2, f.session.hero().lives());
        assertEquals(new Position(1, 1), f.session.hero().position());
        assertEquals(GameStatus.IN_PROGRESS, r.status());
        LifeLost lost = assertInstanceOf(LifeLost.class, r.events().get(1));
        assertEquals(LifeLost.WELL, lost.cause());
        assertEquals(2, lost.livesRemaining());
        assertEquals(new Position(1, 1), lost.respawn());
    }

    @Test
    void heroWalkingIntoAnEnemyLosesALife() {
        Enemy enemy = new Enemy(1, new Position(2, 1), new FixedStrategy());
        Fixture f = corridor(List.of(enemy));
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(2, f.session.hero().lives());
        assertEquals(new Position(1, 1), f.session.hero().position());
        assertEquals(LifeLost.ENEMY_CONTACT, ((LifeLost) r.events().get(1)).cause());
    }

    @Test
    void enemyWalkingIntoTheHeroCostsALife() {
        Enemy enemy = new Enemy(1, new Position(3, 1), new FixedStrategy(new Position(2, 1)));
        Fixture f = corridor(List.of(enemy));
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(new Position(2, 1), enemy.position());
        assertEquals(2, f.session.hero().lives());
        assertEquals(new Position(1, 1), f.session.hero().position());
        assertEquals(2, r.events().size());
        assertEquals(LifeLost.ENEMY_CONTACT, ((LifeLost) r.events().get(1)).cause());
    }

    @Test
    void lastLifeLostEndsTheGameAsLostAndSkipsEnemiesAndSpawn() {
        FixedStrategy strategy = new FixedStrategy(new Position(2, 2));
        ScriptedRandom random = new ScriptedRandom().doubles(0.0);
        Enemy enemy = new Enemy(1, new Position(3, 2), strategy);
        Fixture f = new Fixture(TestMazes.of("######", "#SW.E#", "#....#", "######"), random, List.of(enemy),
                new ProbabilisticGemSpawner(new com.alexu.cse223.labyrinth.domain.model.GameConfig(1.0, 3)));
        f.session.hero().loseLife();
        f.session.hero().loseLife();
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(GameStatus.LOST, r.status());
        assertEquals(0, f.session.hero().lives());
        GameEnded ended = assertInstanceOf(GameEnded.class, r.events().get(r.events().size() - 1));
        assertEquals(GameStatus.LOST, ended.result());
        assertEquals(0, ended.score().livesRemaining());
        assertEquals(List.of("HeroMoved", "LifeLost", "GameEnded"), r.events().stream().map(DomainEvent::type).toList());
        assertEquals(0, strategy.calls);
        assertEquals(new Position(3, 2), enemy.position());
        assertEquals(0, random.draws);
        assertTrue(f.session.gems().isEmpty());
    }

    // ---------- loophole

    @Test
    void loopholeTeleportsWithoutLosingALifeAndDoesNotRetrigger() {
        Fixture f = new Fixture(TestMazes.of("#########", "#S.1..1E#", "#########"),
                new ScriptedRandom(), List.of());
        f.engine.play(f.session, Direction.RIGHT);
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(new Position(6, 1), f.session.hero().position());
        assertEquals(3, f.session.hero().lives());
        TeleportedThroughLoophole t = assertInstanceOf(TeleportedThroughLoophole.class, r.events().get(1));
        assertEquals(new Position(3, 1), t.from());
        assertEquals(new Position(6, 1), t.to());
        assertEquals(2, r.events().size());
    }

    @Test
    void steppingOntoTheLoopholeAgainFromANeighbourTriggersItAgain() {
        Fixture f = new Fixture(TestMazes.of("#########", "#S.1..1E#", "#########"),
                new ScriptedRandom(), List.of());
        f.engine.play(f.session, Direction.RIGHT);
        f.engine.play(f.session, Direction.RIGHT);
        f.engine.play(f.session, Direction.LEFT);
        assertEquals(new Position(5, 1), f.session.hero().position());
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(new Position(3, 1), f.session.hero().position());
        assertEquals(2, f.observer.ofType(TeleportedThroughLoophole.class).size());
    }

    // ---------- gems

    @Test
    void gemGivesALifeAndDisappears() {
        Fixture f = corridor(List.of());
        f.session.addGem(new Gem(new Position(2, 1)));
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(4, f.session.hero().lives());
        assertEquals(1, f.session.hero().gemsCollected());
        assertTrue(f.session.gems().isEmpty());
        GemCollected g = assertInstanceOf(GemCollected.class, r.events().get(1));
        assertEquals(4, g.livesRemaining());
        assertEquals(1, g.gemsCollected());
    }

    @Test
    void gemAtFiveLivesIsConsumedAndCountedButLivesStayAtFive() {
        Fixture f = corridor(List.of());
        f.session.hero().collectGem();
        f.session.hero().collectGem();
        f.session.addGem(new Gem(new Position(2, 1)));
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(5, f.session.hero().lives());
        assertEquals(3, f.session.hero().gemsCollected());
        assertTrue(f.session.gems().isEmpty());
    }

    @Test
    void contactOnAGemCellStopsThePickUp() {
        Enemy enemy = new Enemy(1, new Position(2, 1), new FixedStrategy());
        Fixture f = corridor(List.of(enemy));
        f.session.addGem(new Gem(new Position(2, 1)));
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(2, f.session.hero().lives());
        assertEquals(0, f.session.hero().gemsCollected());
        assertEquals(1, f.session.gems().size());
    }

    @Test
    void spawnerIsAskedOnceAtTheEndOfEveryAcceptedTurn() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0, 0.99).ints(0);
        Fixture f = new Fixture(TestMazes.of(CORRIDOR), random, List.of(),
                new ProbabilisticGemSpawner(new com.alexu.cse223.labyrinth.domain.model.GameConfig(0.5, 3)));
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(1, f.session.gems().size());
        assertEquals(new Position(3, 1), f.session.gems().get(0).position());
        assertEquals(2, r.events().size());
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(3, random.draws);
    }

    // ---------- win / lose / finished

    @Test
    void steppingOnTheExitWinsAndStopsTheTurnEarly() {
        FixedStrategy strategy = new FixedStrategy(new Position(4, 2));
        ScriptedRandom random = new ScriptedRandom();
        Enemy enemy = new Enemy(1, new Position(5, 2), strategy);
        Fixture f = new Fixture(TestMazes.of("########", "#S.E...#", "#......#", "########"), random, List.of(enemy));
        f.engine.play(f.session, Direction.RIGHT);
        int callsBefore = strategy.calls;
        Position enemyBefore = enemy.position();
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(GameStatus.WON, r.status());
        assertTrue(f.session.isFinished());
        GameEnded ended = assertInstanceOf(GameEnded.class, r.events().get(r.events().size() - 1));
        assertEquals(GameStatus.WON, ended.result());
        assertEquals(2, ended.score().turns());
        assertEquals(3, ended.score().livesRemaining());
        assertEquals(Duration.ofSeconds(90), ended.score().elapsed());
        assertEquals(callsBefore, strategy.calls, "enemies must not be asked to move in the winning turn");
        assertEquals(enemyBefore, enemy.position());
        assertEquals(0, random.draws);
    }

    @Test
    void enemiesDoNotMoveAndNothingSpawnsWhenTheHeroWins() {
        FixedStrategy strategy = new FixedStrategy(new Position(3, 1));
        ScriptedRandom random = new ScriptedRandom().doubles(0.0);
        Fixture f = new Fixture(TestMazes.of("########", "#S.E...#", "#......#", "########"), random,
                List.of(new Enemy(1, new Position(5, 2), strategy)),
                new ProbabilisticGemSpawner(new com.alexu.cse223.labyrinth.domain.model.GameConfig(1.0, 3)));
        f.engine.play(f.session, Direction.RIGHT);
        int callsBefore = strategy.calls;
        int drawsBefore = random.draws;
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(GameStatus.WON, f.session.status());
        assertEquals(callsBefore, strategy.calls);
        assertEquals(drawsBefore, random.draws);
    }

    @Test
    void movesAfterTheGameEndedAreRejected() {
        Fixture f = new Fixture(TestMazes.of("####", "#SE#", "####"), new ScriptedRandom(), List.of());
        f.engine.play(f.session, Direction.RIGHT);
        int events = f.observer.events.size();
        assertThrows(GameFinishedException.class, () -> f.engine.play(f.session, Direction.LEFT));
        assertEquals(1, f.session.turn());
        assertEquals(events, f.observer.events.size());
    }

    // ---------- enemies

    @Test
    void enemiesMoveInIdOrderAndNeverShareACell() {
        Enemy e1 = new Enemy(1, new Position(5, 1), new FixedStrategy(new Position(4, 1)));
        Enemy e2 = new Enemy(2, new Position(4, 1), new FixedStrategy(new Position(3, 1)));
        Fixture f = corridor(List.of(e2, e1));
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(new Position(5, 1), e1.position());
        assertEquals(new Position(3, 1), e2.position());
    }

    @Test
    void twoEnemiesCannotBothLandOnTheHeroInTheSameTurn() {
        String[] room = {
                "########",
                "#S.....#",
                "#......#",
                "#......#",
                "#......#",
                "#......#",
                "#.....E#",
                "########"};
        // The hero steps RIGHT to (2,1). Both enemies want exactly that cell.
        Enemy e1 = new Enemy(1, new Position(3, 1), new FixedStrategy(new Position(2, 1)));
        Enemy e2 = new Enemy(2, new Position(2, 2), new FixedStrategy(new Position(2, 1)));
        Fixture f = new Fixture(TestMazes.of(room), new ScriptedRandom(), List.of(e1, e2));
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        // Enemy 1 (lower id) reaches the hero's cell; enemy 2 must be refused and stay where it was.
        assertEquals(new Position(2, 1), e1.position());
        assertEquals(new Position(2, 2), e2.position());
        // Exactly one contact: one life lost, not two.
        assertEquals(2, f.session.hero().lives());
        assertEquals(1L, r.events().stream().filter(ev -> ev instanceof LifeLost).count());
    }

    @Test
    void illegalStrategyAnswersAreTreatedAsStay() {
        Enemy toWall = new Enemy(1, new Position(4, 1), new FixedStrategy(new Position(4, 0)));
        Enemy teleporting = new Enemy(2, new Position(5, 1), new FixedStrategy(new Position(1, 1)));
        Fixture f = corridor(List.of(toWall, teleporting));
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(new Position(4, 1), toWall.position());
        assertEquals(new Position(5, 1), teleporting.position());
    }

    @Test
    void enemyStrategyCanBeSwappedAtRunTime() {
        Enemy e = new Enemy(1, new Position(5, 1), new FixedStrategy());
        Fixture f = corridor(List.of(e));
        e.changeStrategy(new FixedStrategy(new Position(4, 1)));
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(new Position(4, 1), e.position());
    }

    // ---------- input contract, turn counter, event order

    @Test
    void movesOffEveryEdgeOfTheGridAreRejected() {
        Fixture f = new Fixture(TestMazes.of("..E", "...", "..S"), new ScriptedRandom(), List.of());
        assertThrows(IllegalMoveException.class, () -> f.engine.play(f.session, Direction.RIGHT));
        assertThrows(IllegalMoveException.class, () -> f.engine.play(f.session, Direction.DOWN));
        assertEquals(new Position(2, 2), f.session.hero().position());
        assertEquals(0, f.session.turn());
        assertTrue(f.observer.events.isEmpty());
    }

    @Test
    void nullSessionOrDirectionIsRejectedBeforeAnythingChanges() {
        Fixture f = corridor(List.of());
        assertThrows(NullPointerException.class, () -> f.engine.play(null, Direction.RIGHT));
        assertThrows(NullPointerException.class, () -> f.engine.play(f.session, null));
        assertThrows(NullPointerException.class, () -> f.engine.start(null));
        assertEquals(0, f.session.turn());
        assertTrue(f.observer.events.isEmpty());
    }

    @Test
    void turnCounterCountsOnlyAcceptedMoves() {
        Fixture f = corridor(List.of());
        f.engine.play(f.session, Direction.RIGHT);
        assertThrows(IllegalMoveException.class, () -> f.engine.play(f.session, Direction.UP));
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(2, f.session.turn());
        assertEquals(List.of(1, 2), f.observer.events.stream().map(DomainEvent::turn).toList());
    }

    @Test
    void eventsOfOneTurnAreInOccurrenceOrderGemPickUpBeforeSpawn() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0).ints(0);
        Fixture f = new Fixture(TestMazes.of(CORRIDOR), random, List.of(),
                new ProbabilisticGemSpawner(new com.alexu.cse223.labyrinth.domain.model.GameConfig(1.0, 3)));
        f.session.addGem(new Gem(new Position(2, 1)));
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(List.of("HeroMoved", "GemCollected", "GemSpawned"),
                r.events().stream().map(DomainEvent::type).toList());
        assertEquals(r.events(), f.observer.events);
    }

    @Test
    void teleportTurnReportsMoveThenTeleportThenNothingElse() {
        Fixture f = new Fixture(TestMazes.of("#########", "#S1...1E#", "#########"), new ScriptedRandom(), List.of());
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(List.of("HeroMoved", "TeleportedThroughLoophole"),
                r.events().stream().map(DomainEvent::type).toList());
        HeroMoved moved = (HeroMoved) r.events().get(0);
        assertEquals(new Position(2, 1), moved.to());
    }

    @Test
    void turnResultEventsCannotBeModified() {
        Fixture f = corridor(List.of());
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertThrows(UnsupportedOperationException.class, () -> r.events().clear());
    }

    // ---------- enemy contact and termination

    @Test
    void enemyWalkingOntoTheHeroOnTheLastLifeLosesTheGameAndSkipsTheSpawn() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0);
        Enemy enemy = new Enemy(1, new Position(3, 1), new FixedStrategy(new Position(2, 1)));
        Fixture f = new Fixture(TestMazes.of(CORRIDOR), random, List.of(enemy),
                new ProbabilisticGemSpawner(new com.alexu.cse223.labyrinth.domain.model.GameConfig(1.0, 3)));
        f.session.hero().loseLife();
        f.session.hero().loseLife();
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(GameStatus.LOST, r.status());
        assertEquals(List.of("HeroMoved", "LifeLost", "GameEnded"),
                r.events().stream().map(DomainEvent::type).toList());
        assertEquals(new Position(1, 1), f.session.hero().position());
        assertEquals(0, random.draws, "no spawn roll after the game is lost");
        assertTrue(f.session.gems().isEmpty());
    }

    @Test
    void heroWalkingIntoAnEnemyOnTheLastLifeLosesBeforeAnyEnemyMoves() {
        FixedStrategy strategy = new FixedStrategy(new Position(3, 1));
        Enemy enemy = new Enemy(1, new Position(2, 1), strategy);
        Fixture f = corridor(List.of(enemy));
        f.session.hero().loseLife();
        f.session.hero().loseLife();
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(GameStatus.LOST, r.status());
        assertEquals(0, strategy.calls);
        assertEquals(new Position(2, 1), enemy.position());
    }

    @Test
    void anEnemyThatStepsOnTheHeroCostsExactlyOneLifeAndTheRespawnCausesNoSecondContact() {
        Enemy e1 = new Enemy(1, new Position(3, 1), new FixedStrategy(new Position(2, 1)));
        Fixture f = corridor(List.of(e1));
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(1L, r.events().stream().filter(ev -> ev instanceof LifeLost).count());
        assertEquals(2, f.session.hero().lives());
        assertEquals(new Position(1, 1), f.session.hero().position());
        assertTrue(f.session.enemyAt(f.session.maze().entrance()).isEmpty());
    }

    @Test
    void movesAfterALossAreRejectedAndChangeNothing() {
        Fixture f = new Fixture(TestMazes.of("#####", "#SWE#", "#####"), new ScriptedRandom(), List.of());
        f.session.hero().loseLife();
        f.session.hero().loseLife();
        f.engine.play(f.session, Direction.RIGHT);
        int events = f.observer.events.size();
        assertThrows(GameFinishedException.class, () -> f.engine.play(f.session, Direction.RIGHT));
        assertEquals(1, f.session.turn());
        assertEquals(events, f.observer.events.size());
        assertEquals(GameStatus.LOST, f.session.status());
    }

    // ---------- extensibility

    @Test
    void aNewCellEffectWorksWithoutChangingTheEngine() {
        int[] applied = {0};
        CellEffect custom = new CellEffect() {
            @Override
            public com.alexu.cse223.labyrinth.domain.model.CellType appliesTo() {
                return com.alexu.cse223.labyrinth.domain.model.CellType.FLOOR;
            }

            @Override
            public void apply(com.alexu.cse223.labyrinth.domain.model.GameSession s, List<DomainEvent> events) {
                applied[0]++;
            }
        };
        Fixture f = new Fixture(TestMazes.of(CORRIDOR), new ScriptedRandom(), List.of(),
                (s, e) -> java.util.Optional.empty(), CellEffectRegistry.withDefaultsAnd(custom));
        f.engine.play(f.session, Direction.RIGHT);
        assertEquals(1, applied[0]);
    }

    // ---------- start event and replay

    @Test
    void startPublishesGameStartedWithTheInitialValues() {
        Fixture f = corridor(List.of());
        f.engine.start(f.session);
        GameStarted s = assertInstanceOf(GameStarted.class, f.observer.events.get(0));
        assertEquals("omar", s.playerName());
        assertEquals(3, s.lives());
        assertEquals(new Position(1, 1), s.hero());
        assertEquals(List.of(new Position(6, 1)), s.exits());
        assertEquals(0, s.turn());
    }

    @Test
    void sameSeedReplaysTheSameGameAndADifferentSeedDoesNot() {
        List<?> a = playScriptedGame(42L);
        List<?> b = playScriptedGame(42L);
        List<?> c = playScriptedGame(7L);
        assertFalse(a.isEmpty());
        assertEquals(a, b);
        assertFalse(a.equals(c));
    }

    private List<Object> playScriptedGame(long seed) {
        com.alexu.cse223.labyrinth.infrastructure.SeededRandomSource random =
                new com.alexu.cse223.labyrinth.infrastructure.SeededRandomSource(seed);
        var maze = TestMazes.of(
                "##########",
                "#S.......#",
                "#........#",
                "#........#",
                "#........#",
                "#.......E#",
                "##########");
        var strategy = new com.alexu.cse223.labyrinth.domain.strategy.RandomWalkStrategy();
        Fixture f = new Fixture(maze, random,
                List.of(new Enemy(1, new Position(7, 1), strategy), new Enemy(2, new Position(3, 4), strategy)),
                new ProbabilisticGemSpawner(new com.alexu.cse223.labyrinth.domain.model.GameConfig(0.5, 3)));
        Direction[] script = {Direction.RIGHT, Direction.DOWN, Direction.RIGHT, Direction.DOWN, Direction.LEFT,
                Direction.UP, Direction.RIGHT, Direction.RIGHT, Direction.DOWN, Direction.DOWN, Direction.LEFT,
                Direction.UP, Direction.UP, Direction.RIGHT, Direction.DOWN, Direction.DOWN, Direction.RIGHT,
                Direction.RIGHT, Direction.UP, Direction.DOWN};
        List<Object> trace = new java.util.ArrayList<>();
        for (Direction d : script) {
            if (f.session.isFinished()) {
                break;
            }
            try {
                f.engine.play(f.session, d);
            } catch (IllegalMoveException ignored) {
                trace.add("rejected");
            }
            trace.add(f.session.hero().position());
            f.session.enemies().forEach(e -> trace.add(e.position()));
        }
        trace.addAll(f.observer.events);
        return trace;
    }

    // ---------- rejected moves leave no trace (spec step 2)

    @Test
    void aMoveOffTheGridDrawsNoRandomNumbersAndTouchesNothing() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0).ints(0);
        FixedStrategy strategy = new FixedStrategy(new Position(2, 1));
        Enemy enemy = new Enemy(1, new Position(1, 1), strategy);
        Fixture f = new Fixture(TestMazes.of("S.E", "..."), random, List.of(enemy),
                new ProbabilisticGemSpawner(new GameConfig(1.0, 3)));
        assertThrows(IllegalMoveException.class, () -> f.engine.play(f.session, Direction.LEFT));
        assertThrows(IllegalMoveException.class, () -> f.engine.play(f.session, Direction.UP));
        assertEquals(new Position(0, 0), f.session.hero().position());
        assertEquals(3, f.session.hero().lives());
        assertEquals(0, f.session.turn());
        assertEquals(GameStatus.IN_PROGRESS, f.session.status());
        assertEquals(0, random.draws, "a rejected move must not draw a random number (no spawn roll)");
        assertEquals(0, strategy.calls, "a rejected move must not ask enemies to move");
        assertEquals(new Position(1, 1), enemy.position());
        assertTrue(f.session.gems().isEmpty());
        assertTrue(f.observer.events.isEmpty());
    }

    @Test
    void rejectedMovesInTheMiddleOfAGameDoNotChangeTheSeededReplay() {
        Replay clean = replay(42L, false);
        Replay noisy = replay(42L, true);
        assertTrue(noisy.rejected() > 0, "the noisy run must really contain rejected moves");
        assertFalse(clean.events().isEmpty());
        assertEquals(clean.events(), noisy.events());
        assertEquals(clean.positions(), noisy.positions());
    }

    private record Replay(List<DomainEvent> events, List<Object> positions, int rejected) {
    }

    private Replay replay(long seed, boolean tryIllegalMovesFirst) {
        var maze = TestMazes.of(
                "##########",
                "#S.......#",
                "#........#",
                "#........#",
                "#........#",
                "#.......E#",
                "##########");
        var strategy = new RandomWalkStrategy();
        Fixture f = new Fixture(maze, new SeededRandomSource(seed),
                List.of(new Enemy(1, new Position(7, 1), strategy), new Enemy(2, new Position(3, 4), strategy)),
                new ProbabilisticGemSpawner(new GameConfig(0.5, 3)));
        Direction[] script = {Direction.RIGHT, Direction.DOWN, Direction.RIGHT, Direction.DOWN, Direction.LEFT,
                Direction.UP, Direction.RIGHT, Direction.RIGHT, Direction.DOWN, Direction.LEFT, Direction.UP,
                Direction.RIGHT, Direction.DOWN, Direction.RIGHT, Direction.UP, Direction.DOWN};
        List<Object> positions = new java.util.ArrayList<>();
        int rejected = 0;
        for (Direction d : script) {
            if (f.session.isFinished()) {
                break;
            }
            if (tryIllegalMovesFirst) {
                for (Direction bad : Direction.values()) {
                    Position target = f.session.hero().position().translate(bad);
                    if (!maze.inBounds(target) || maze.typeAt(target) == CellType.WALL) {
                        assertThrows(IllegalMoveException.class, () -> f.engine.play(f.session, bad));
                        rejected++;
                        break;
                    }
                }
            }
            try {
                f.engine.play(f.session, d);
            } catch (IllegalMoveException ignored) {
                positions.add("rejected");
            }
            positions.add(f.session.hero().position());
            f.session.enemies().forEach(e -> positions.add(e.position()));
        }
        return new Replay(List.copyOf(f.observer.events), positions, rejected);
    }

    // ---------- gem spawning through the engine (spec step 7)

    @Test
    void gemsOnTheBoardNeverExceedGAndEverySpawnLandsOnAFreeFloorCell() {
        Enemy parked = new Enemy(1, new Position(3, 3), new FixedStrategy());
        Fixture f = new Fixture(
                TestMazes.of("#######", "#S....#", "#.....#", "#.....#", "#....E#", "#######"),
                new SeededRandomSource(11L), List.of(parked),
                new ProbabilisticGemSpawner(new GameConfig(1.0, 2)));
        int mostGemsSeen = 0;
        int spawns = 0;
        for (int turn = 0; turn < 40; turn++) {
            TurnResult r = f.engine.play(f.session, turn % 2 == 0 ? Direction.RIGHT : Direction.LEFT);
            List<Gem> gems = f.session.gems();
            assertTrue(gems.size() <= 2, "more than G gems on the board after turn " + (turn + 1));
            assertEquals(gems.size(), gems.stream().map(Gem::position).distinct().count(), "two gems share a cell");
            mostGemsSeen = Math.max(mostGemsSeen, gems.size());
            for (GemSpawned s : r.events().stream().filter(GemSpawned.class::isInstance)
                    .map(GemSpawned.class::cast).toList()) {
                spawns++;
                assertEquals(CellType.FLOOR, f.session.maze().typeAt(s.at()));
                assertFalse(s.at().equals(f.session.hero().position()), "gem spawned under the hero");
                assertFalse(s.at().equals(parked.position()), "gem spawned under an enemy");
            }
        }
        assertEquals(2, mostGemsSeen, "with p = 1 the board must fill up to G");
        assertTrue(spawns >= 2);
    }

    // ---------- event order when contact and spawn share a turn

    @Test
    void enemyContactAfterEnemyMovementIsPublishedBeforeTheGemSpawnOfTheSameTurn() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0).ints(0);
        Enemy enemy = new Enemy(1, new Position(3, 1), new FixedStrategy(new Position(2, 1)));
        Fixture f = new Fixture(TestMazes.of(CORRIDOR), random, List.of(enemy),
                new ProbabilisticGemSpawner(new GameConfig(1.0, 3)));
        TurnResult r = f.engine.play(f.session, Direction.RIGHT);
        assertEquals(List.of("HeroMoved", "LifeLost", "GemSpawned"),
                r.events().stream().map(DomainEvent::type).toList());
        assertEquals(LifeLost.ENEMY_CONTACT, ((LifeLost) r.events().get(1)).cause());
        // Free floor cells in row-major order are (3,1), (4,1), (5,1); the enemy stands on (2,1).
        assertEquals(new Position(3, 1), ((GemSpawned) r.events().get(2)).at());
        assertEquals(2, random.draws);
        assertEquals(r.events(), f.observer.events);
    }
}
