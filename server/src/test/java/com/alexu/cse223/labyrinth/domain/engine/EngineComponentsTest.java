package com.alexu.cse223.labyrinth.domain.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.events.GemSpawned;
import com.alexu.cse223.labyrinth.domain.events.LifeLost;
import com.alexu.cse223.labyrinth.domain.events.TeleportedThroughLoophole;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.GameSetup;
import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import com.alexu.cse223.labyrinth.infrastructure.SeededRandomSource;
import com.alexu.cse223.labyrinth.support.FixedStrategy;
import com.alexu.cse223.labyrinth.support.Fixture;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class EngineComponentsTest {

    private GameSession session(RandomSource random, List<Enemy> enemies) {
        return new GameSession("g", new GameSetup("p", "m", "easy", 1L),
                TestMazes.of("######", "#S...#", "#..E.#", "######"), enemies, random, Fixture.T0);
    }

    @Test
    void registryFindsEffectsOnlyForWellLoopholeAndExit() {
        CellEffectRegistry r = CellEffectRegistry.withDefaults();
        assertTrue(r.effectFor(CellType.WELL).isPresent());
        assertTrue(r.effectFor(CellType.LOOPHOLE).isPresent());
        assertTrue(r.effectFor(CellType.EXIT).isPresent());
        assertTrue(r.effectFor(CellType.FLOOR).isEmpty());
        assertTrue(r.effectFor(CellType.ENTRANCE).isEmpty());
        assertTrue(r.effectFor(CellType.WALL).isEmpty());
    }

    @Test
    void registryAcceptsANewEffectWithoutChangingTheEngine() {
        CellEffect custom = new CellEffect() {
            @Override
            public CellType appliesTo() {
                return CellType.FLOOR;
            }

            @Override
            public void apply(GameSession s, List<DomainEvent> events) {
                s.hero().loseLife();
            }
        };
        CellEffectRegistry r = new CellEffectRegistry(List.of(custom));
        assertTrue(r.effectFor(CellType.FLOOR).isPresent());
        assertTrue(r.effectFor(CellType.WELL).isEmpty());
    }

    @Test
    void lifeLossReturnsHeroToEntranceAndLosesTheGameAtZero() {
        GameSession s = session(new ScriptedRandom(), List.of());
        s.hero().moveTo(new Position(3, 1));
        List<DomainEvent> events = new ArrayList<>();
        LifeLoss.apply(s, LifeLost.WELL, events);
        assertEquals(2, s.hero().lives());
        assertEquals(new Position(1, 1), s.hero().position());
        assertEquals(GameStatus.IN_PROGRESS, s.status());
        LifeLoss.apply(s, LifeLost.WELL, events);
        LifeLoss.apply(s, LifeLost.WELL, events);
        assertEquals(GameStatus.LOST, s.status());
        assertEquals(3, events.size());
    }

    @Test
    void collisionResolverOnlyFiresWhenSharingACell() {
        GameSession s = session(new ScriptedRandom(), List.of(new Enemy(1, new Position(2, 1), new FixedStrategy())));
        CollisionResolver c = new CollisionResolver();
        List<DomainEvent> events = new ArrayList<>();
        assertFalse(c.resolveContact(s, events));
        assertTrue(events.isEmpty());
        s.hero().moveTo(new Position(2, 1));
        assertTrue(c.resolveContact(s, events));
        assertEquals(1, events.size());
    }

    @Test
    void spawnerPlacesAGemOnTheChosenFreeCellWhenTheRollIsLow() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.10).ints(2);
        GameSession s = session(random, List.of());
        List<DomainEvent> events = new ArrayList<>();
        Optional<Gem> gem = new ProbabilisticGemSpawner(GameConfig.DEFAULT).trySpawn(s, events);
        assertTrue(gem.isPresent());
        assertEquals(new Position(4, 1), gem.get().position());
        assertEquals(new GemSpawned("g", 0, new Position(4, 1)), events.get(0));
        assertEquals(2, random.draws);
    }

    @Test
    void spawnerDoesNothingWhenTheRollIsHighButStillDrawsOnce() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.15);
        GameSession s = session(random, List.of());
        assertTrue(new ProbabilisticGemSpawner(GameConfig.DEFAULT).trySpawn(s, new ArrayList<>()).isEmpty());
        assertEquals(1, random.draws);
        assertTrue(s.gems().isEmpty());
    }

    @Test
    void spawnerRespectsTheMaximumNumberOfGems() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0);
        GameSession s = session(random, List.of());
        s.addGem(new Gem(new Position(2, 1)));
        assertTrue(new ProbabilisticGemSpawner(new GameConfig(1.0, 1)).trySpawn(s, new ArrayList<>()).isEmpty());
        assertEquals(1, s.gems().size());
    }

    @Test
    void spawnerSkipsWhenNoFreeCellExists() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0);
        GameSession s = new GameSession("g", new GameSetup("p", "m", "easy", 1L),
                TestMazes.of("####", "#SE#", "####"), List.of(), random, Fixture.T0);
        assertTrue(new ProbabilisticGemSpawner(new GameConfig(1.0, 3)).trySpawn(s, new ArrayList<>()).isEmpty());
    }

    @Test
    void spawnerNeverPlacesAGemOnHeroEnemyOrExistingGem() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        GameSession s = session(random, List.of(new Enemy(1, new Position(2, 1), new FixedStrategy())));
        ProbabilisticGemSpawner spawner = new ProbabilisticGemSpawner(new GameConfig(1.0, 99));
        for (int i = 0; i < 5; i++) {
            spawner.trySpawn(s, new ArrayList<>());
        }
        assertEquals(5L, s.gems().stream().map(Gem::position).distinct().count());
        assertFalse(s.gemAt(new Position(1, 1)).isPresent());
        assertFalse(s.gemAt(new Position(2, 1)).isPresent());
    }

    // ---------- cell effects, one by one

    @Test
    void everyEffectReportsTheCellTypeItBelongsTo() {
        assertEquals(CellType.WELL, new WellEffect().appliesTo());
        assertEquals(CellType.LOOPHOLE, new LoopholeEffect().appliesTo());
        assertEquals(CellType.EXIT, new ExitEffect().appliesTo());
    }

    @Test
    void wellEffectCostsExactlyOneLifeSendsHeroToTheEntranceAndReportsIt() {
        GameSession s = session(new ScriptedRandom(), List.of());
        s.incrementTurn();
        s.hero().moveTo(new Position(3, 1));
        List<DomainEvent> events = new ArrayList<>();
        new WellEffect().apply(s, events);
        assertEquals(2, s.hero().lives());
        assertEquals(new Position(1, 1), s.hero().position());
        assertEquals(GameStatus.IN_PROGRESS, s.status());
        assertEquals(List.of(new LifeLost("g", 1, LifeLost.WELL, 2, new Position(1, 1))), events);
    }

    @Test
    void wellEffectOnTheLastLifeFinishesTheGameAsLost() {
        GameSession s = session(new ScriptedRandom(), List.of());
        s.hero().loseLife();
        s.hero().loseLife();
        new WellEffect().apply(s, new ArrayList<>());
        assertEquals(0, s.hero().lives());
        assertEquals(GameStatus.LOST, s.status());
    }

    @Test
    void loopholeEffectMovesToThePartnerWithoutLifeLossAndWithoutChainingTheDestination() {
        GameSession s = new GameSession("g", new GameSetup("p", "m", "easy", 1L),
                TestMazes.of("########", "#S1..1E#", "########"), List.of(), new ScriptedRandom(), Fixture.T0);
        s.incrementTurn();
        s.hero().moveTo(new Position(2, 1));
        List<DomainEvent> events = new ArrayList<>();
        new LoopholeEffect().apply(s, events);
        assertEquals(new Position(5, 1), s.hero().position());
        assertEquals(3, s.hero().lives());
        assertEquals(List.of(new TeleportedThroughLoophole("g", 1, new Position(2, 1), new Position(5, 1))), events);
        assertEquals(GameStatus.IN_PROGRESS, s.status());
    }

    @Test
    void exitEffectFinishesTheGameAsWonAndCreatesNoEventOfItsOwn() {
        GameSession s = session(new ScriptedRandom(), List.of());
        List<DomainEvent> events = new ArrayList<>();
        new ExitEffect().apply(s, events);
        assertEquals(GameStatus.WON, s.status());
        assertTrue(events.isEmpty(), "GameEnded is published by the engine, once per game, as the last event");
    }

    // ---------- registry rules

    @Test
    void registryRejectsTwoEffectsForTheSameCellType() {
        assertThrows(IllegalArgumentException.class,
                () -> new CellEffectRegistry(List.of(new WellEffect(), new WellEffect())));
        assertThrows(IllegalArgumentException.class, () -> CellEffectRegistry.withDefaultsAnd(new ExitEffect()));
    }

    @Test
    void registryRejectsNullInput() {
        assertThrows(NullPointerException.class, () -> new CellEffectRegistry(null));
        assertThrows(NullPointerException.class, () -> new CellEffectRegistry(java.util.Arrays.asList(new WellEffect(), null)));
    }

    @Test
    void registryKeepsTheDefaultsWhenAnExtraEffectIsAdded() {
        CellEffect onEntrance = new CellEffect() {
            @Override
            public CellType appliesTo() {
                return CellType.ENTRANCE;
            }

            @Override
            public void apply(GameSession s, List<DomainEvent> events) {
            }
        };
        CellEffectRegistry r = CellEffectRegistry.withDefaultsAnd(onEntrance);
        assertTrue(r.effectFor(CellType.ENTRANCE).isPresent());
        assertInstanceOf(WellEffect.class, r.effectFor(CellType.WELL).orElseThrow());
        assertInstanceOf(LoopholeEffect.class, r.effectFor(CellType.LOOPHOLE).orElseThrow());
        assertInstanceOf(ExitEffect.class, r.effectFor(CellType.EXIT).orElseThrow());
    }

    // ---------- collision resolver

    @Test
    void collisionCostsOneLifeSendsHeroToTheEntranceAndReportsEnemyContact() {
        GameSession s = session(new ScriptedRandom(), List.of(new Enemy(1, new Position(2, 1), new FixedStrategy())));
        s.incrementTurn();
        s.hero().moveTo(new Position(2, 1));
        List<DomainEvent> events = new ArrayList<>();
        assertTrue(new CollisionResolver().resolveContact(s, events));
        assertEquals(2, s.hero().lives());
        assertEquals(new Position(1, 1), s.hero().position());
        assertEquals(List.of(new LifeLost("g", 1, LifeLost.ENEMY_CONTACT, 2, new Position(1, 1))), events);
        assertEquals(GameStatus.IN_PROGRESS, s.status());
    }

    @Test
    void collisionOnTheLastLifeFinishesTheGameAsLost() {
        GameSession s = session(new ScriptedRandom(), List.of(new Enemy(1, new Position(2, 1), new FixedStrategy())));
        s.hero().loseLife();
        s.hero().loseLife();
        s.hero().moveTo(new Position(2, 1));
        new CollisionResolver().resolveContact(s, new ArrayList<>());
        assertEquals(GameStatus.LOST, s.status());
        assertEquals(0, s.hero().lives());
    }

    @Test
    void resolvingAgainAfterTheRespawnDoesNotCostAnotherLife() {
        GameSession s = session(new ScriptedRandom(), List.of(new Enemy(1, new Position(2, 1), new FixedStrategy())));
        s.hero().moveTo(new Position(2, 1));
        CollisionResolver c = new CollisionResolver();
        List<DomainEvent> events = new ArrayList<>();
        assertTrue(c.resolveContact(s, events));
        assertFalse(c.resolveContact(s, events));
        assertEquals(2, s.hero().lives());
        assertEquals(1, events.size());
    }

    // ---------- gem spawner

    @Test
    void zeroProbabilityNeverSpawnsButStillDrawsTheRoll() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0);
        GameSession s = session(random, List.of());
        assertTrue(new ProbabilisticGemSpawner(new GameConfig(0.0, 3)).trySpawn(s, new ArrayList<>()).isEmpty());
        assertEquals(1, random.draws);
    }

    @Test
    void zeroMaximumNeverSpawnsAndFullBoardStillDrawsOnlyTheRoll() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0);
        GameSession s = session(random, List.of());
        assertTrue(new ProbabilisticGemSpawner(new GameConfig(1.0, 0)).trySpawn(s, new ArrayList<>()).isEmpty());
        assertEquals(1, random.draws);
        assertTrue(s.gems().isEmpty());
    }

    @Test
    void spawnerChoosesAmongFreeFloorCellsOnlyInRowMajorOrder() {
        // Floor cells: (2,1) enemy, (3,1) gem, (4,1) free, (1,2) free, (2,2) free, (4,2) free; hero on (1,1) entrance.
        ScriptedRandom random = new ScriptedRandom().doubles(0.0, 0.0).ints(0, 3);
        GameSession s = session(random, List.of(new Enemy(1, new Position(2, 1), new FixedStrategy())));
        s.addGem(new Gem(new Position(3, 1)));
        ProbabilisticGemSpawner spawner = new ProbabilisticGemSpawner(new GameConfig(1.0, 9));
        assertEquals(new Position(4, 1), spawner.trySpawn(s, new ArrayList<>()).orElseThrow().position());
        // (4,1) is now taken: free cells are (1,2), (2,2), (4,2); index 3 % 3 = 0 -> (1,2).
        assertEquals(new Position(1, 2), spawner.trySpawn(s, new ArrayList<>()).orElseThrow().position());
    }

    @Test
    void spawnedEventCarriesGameIdAndTheCurrentTurn() {
        GameSession s = session(new ScriptedRandom().doubles(0.0).ints(0), List.of());
        s.incrementTurn();
        s.incrementTurn();
        s.incrementTurn();
        List<DomainEvent> events = new ArrayList<>();
        new ProbabilisticGemSpawner(GameConfig.DEFAULT).trySpawn(s, events);
        GemSpawned e = assertInstanceOf(GemSpawned.class, events.get(0));
        assertEquals("g", e.gameId());
        assertEquals(3, e.turn());
    }

    @Test
    void sameSeedSpawnsTheSameGemsAndADifferentSeedDoesNot() {
        List<Position> a = spawnTwentyTimes(5L);
        List<Position> b = spawnTwentyTimes(5L);
        List<Position> c = spawnTwentyTimes(6L);
        assertFalse(a.isEmpty());
        assertEquals(a, b);
        assertFalse(a.equals(c));
    }

    private List<Position> spawnTwentyTimes(long seed) {
        GameSession s = session(new SeededRandomSource(seed), List.of());
        ProbabilisticGemSpawner spawner = new ProbabilisticGemSpawner(new GameConfig(0.5, 99));
        List<Position> placed = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            spawner.trySpawn(s, new ArrayList<>()).ifPresent(g -> placed.add(g.position()));
        }
        return placed;
    }

    @Test
    void spawnerNeverPlacesAGemOnTheHeroWhenTheHeroStandsOnAFloorCell() {
        // Floor cells: (2,1) hero, (3,1) enemy, (4,1) gem, so only (1,2), (2,2), (4,2) are free.
        ScriptedRandom random = new ScriptedRandom().doubles(0.0, 0.0, 0.0, 0.0);
        GameSession s = session(random, List.of(new Enemy(1, new Position(3, 1), new FixedStrategy())));
        s.hero().moveTo(new Position(2, 1));
        s.addGem(new Gem(new Position(4, 1)));
        ProbabilisticGemSpawner spawner = new ProbabilisticGemSpawner(new GameConfig(1.0, 99));
        List<Position> placed = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            placed.add(spawner.trySpawn(s, new ArrayList<>()).orElseThrow().position());
        }
        assertEquals(List.of(new Position(1, 2), new Position(2, 2), new Position(4, 2)), placed);
        assertTrue(spawner.trySpawn(s, new ArrayList<>()).isEmpty(), "no free cell is left");
        assertEquals(4, s.gems().size());
    }

    @Test
    void spawnFrequencyOverManyTurnsMatchesTheConfiguredProbability() {
        GameSession s = session(new SeededRandomSource(2026L), List.of());
        ProbabilisticGemSpawner spawner = new ProbabilisticGemSpawner(new GameConfig(0.15, 3));
        int trials = 4000;
        int spawned = 0;
        for (int i = 0; i < trials; i++) {
            Optional<Gem> gem = spawner.trySpawn(s, new ArrayList<>());
            if (gem.isPresent()) {
                spawned++;
                s.removeGemAt(gem.get().position());
            }
        }
        // Expected 600 with a standard deviation of about 23; the seed is fixed, so this can never flake.
        assertTrue(spawned > 0.12 * trials && spawned < 0.18 * trials, "spawned " + spawned + " of " + trials);
    }
}
