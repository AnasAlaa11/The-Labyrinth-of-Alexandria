package com.alexu.cse223.labyrinth.domain.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.events.GemSpawned;
import com.alexu.cse223.labyrinth.domain.events.LifeLost;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.GameSetup;
import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.Gem;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.support.FixedStrategy;
import com.alexu.cse223.labyrinth.support.Fixture;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class EngineComponentsTest {

    private GameSession session(ScriptedRandom random, List<Enemy> enemies) {
        return session(random, enemies, GameConfig.DEFAULT);
    }

    private GameSession session(ScriptedRandom random, List<Enemy> enemies, GameConfig config) {
        return new GameSession("g", new GameSetup("p", "m", "easy", 1L),
                TestMazes.of("######", "#S...#", "#..E.#", "######"), enemies, random, Fixture.T0, config);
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
        Optional<Gem> gem = new ProbabilisticGemSpawner().trySpawn(s, events);
        assertTrue(gem.isPresent());
        assertEquals(new Position(4, 1), gem.get().position());
        assertEquals(new GemSpawned("g", 0, new Position(4, 1)), events.get(0));
        assertEquals(2, random.draws);
    }

    @Test
    void spawnerDoesNothingWhenTheRollIsHighButStillDrawsOnce() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.15);
        GameSession s = session(random, List.of());
        assertTrue(new ProbabilisticGemSpawner().trySpawn(s, new ArrayList<>()).isEmpty());
        assertEquals(1, random.draws);
        assertTrue(s.gems().isEmpty());
    }

    @Test
    void spawnerRespectsTheMaximumNumberOfGems() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0);
        GameSession s = session(random, List.of(), new GameConfig(1.0, 1));
        s.addGem(new Gem(new Position(2, 1)));
        assertTrue(new ProbabilisticGemSpawner().trySpawn(s, new ArrayList<>()).isEmpty());
        assertEquals(1, s.gems().size());
    }

    @Test
    void sharedSpawnerUsesTheConfigurationOfEachSession() {
        ProbabilisticGemSpawner sharedSpawner = new ProbabilisticGemSpawner();
        GameSession gemsDisabled = session(new ScriptedRandom().doubles(0.0), List.of(),
                new GameConfig(1.0, 0));
        GameSession gemsEnabled = session(new ScriptedRandom().doubles(0.0).ints(0), List.of(),
                new GameConfig(1.0, 1));

        assertTrue(sharedSpawner.trySpawn(gemsDisabled, new ArrayList<>()).isEmpty());
        assertTrue(sharedSpawner.trySpawn(gemsEnabled, new ArrayList<>()).isPresent());
        assertTrue(gemsDisabled.gems().isEmpty());
        assertEquals(1, gemsEnabled.gems().size());
    }

    @Test
    void spawnerSkipsWhenNoFreeCellExists() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0);
        GameSession s = new GameSession("g", new GameSetup("p", "m", "easy", 1L),
                TestMazes.of("####", "#SE#", "####"), List.of(), random, Fixture.T0,
                new GameConfig(1.0, 3));
        assertTrue(new ProbabilisticGemSpawner().trySpawn(s, new ArrayList<>()).isEmpty());
    }

    @Test
    void spawnerNeverPlacesAGemOnHeroEnemyOrExistingGem() {
        ScriptedRandom random = new ScriptedRandom().doubles(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        GameSession s = session(random, List.of(new Enemy(1, new Position(2, 1), new FixedStrategy())),
                new GameConfig(1.0, 99));
        ProbabilisticGemSpawner spawner = new ProbabilisticGemSpawner();
        for (int i = 0; i < 5; i++) {
            spawner.trySpawn(s, new ArrayList<>());
        }
        assertEquals(5L, s.gems().stream().map(Gem::position).distinct().count());
        assertFalse(s.gemAt(new Position(1, 1)).isPresent());
        assertFalse(s.gemAt(new Position(2, 1)).isPresent());
    }
}
