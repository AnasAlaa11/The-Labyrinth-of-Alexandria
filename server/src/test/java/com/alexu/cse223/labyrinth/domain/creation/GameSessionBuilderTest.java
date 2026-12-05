package com.alexu.cse223.labyrinth.domain.creation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.model.Enemy;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import com.alexu.cse223.labyrinth.domain.port.RandomSourceFactory;
import com.alexu.cse223.labyrinth.domain.port.SeedProvider;
import com.alexu.cse223.labyrinth.domain.strategy.EasyLevel;
import com.alexu.cse223.labyrinth.domain.strategy.HardLevel;
import com.alexu.cse223.labyrinth.domain.strategy.LevelDefinition;
import com.alexu.cse223.labyrinth.domain.strategy.MediumLevel;
import com.alexu.cse223.labyrinth.domain.strategy.GreedyChaseStrategy;
import com.alexu.cse223.labyrinth.domain.strategy.RandomWalkStrategy;
import com.alexu.cse223.labyrinth.domain.strategy.ShortestPathChaseStrategy;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class GameSessionBuilderTest {

    private static final Instant START = Instant.parse("2026-12-04T10:15:30Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(START, ZoneOffset.UTC);

    @Test
    void rejectsMissingRequiredBuilderValues() {
        GameSessionBuilder builder = new GameSessionBuilder(
                FIXED_CLOCK, () -> 10L, new com.alexu.cse223.labyrinth.infrastructure.SeededRandomSourceFactory());

        assertThrows(NullPointerException.class, builder::build);
    }

    @Test
    void rejectsBlankIdAndPlayerName() {
        GameSessionBuilder blankId = completeBuilder(new EasyLevel(2), roomyMaze(), 1L);
        blankId.withId(" ");
        assertThrows(IllegalArgumentException.class, blankId::build);

        GameSessionBuilder blankName = completeBuilder(new EasyLevel(2), roomyMaze(), 1L);
        blankName.withPlayerName("  ");
        assertThrows(IllegalArgumentException.class, blankName::build);
    }

    @Test
    void suppliedSeedIsRetainedAndBypassesSeedProvider() {
        AtomicInteger seedCalls = new AtomicInteger();
        AtomicInteger factoryCalls = new AtomicInteger();
        AtomicLong factorySeed = new AtomicLong(Long.MIN_VALUE);
        RandomSource expectedRandom = new ZeroRandomSource();
        RandomSourceFactory factory = seed -> {
            factoryCalls.incrementAndGet();
            factorySeed.set(seed);
            return expectedRandom;
        };

        GameSession session = new GameSessionBuilder(FIXED_CLOCK,
                () -> {
                    seedCalls.incrementAndGet();
                    return -1L;
                }, factory)
                .withId("session-1")
                .withPlayerName("Anas")
                .withMaze(roomyMaze())
                .withLevel(new EasyLevel(2))
                .withSeed(8_765_432_109L)
                .withConfig(GameConfig.DEFAULT)
                .build();

        assertEquals(8_765_432_109L, session.setup().seed());
        assertEquals(0, seedCalls.get());
        assertEquals(1, factoryCalls.get());
        assertEquals(8_765_432_109L, factorySeed.get());
        assertSame(expectedRandom, session.random());
    }

    @Test
    void omittedSeedIsRequestedExactlyOnceAndStoredInSetup() {
        AtomicInteger seedCalls = new AtomicInteger();
        AtomicInteger factoryCalls = new AtomicInteger();
        AtomicLong factorySeed = new AtomicLong();
        long resolvedSeed = -7_654_321L;
        RandomSourceFactory factory = seed -> {
            factoryCalls.incrementAndGet();
            factorySeed.set(seed);
            return new ZeroRandomSource();
        };

        GameSession session = new GameSessionBuilder(FIXED_CLOCK,
                () -> {
                    seedCalls.incrementAndGet();
                    return resolvedSeed;
                }, factory)
                .withId("session-omitted-seed")
                .withPlayerName("Player")
                .withMaze(roomyMaze())
                .withLevel(new EasyLevel(2))
                .withConfig(GameConfig.DEFAULT)
                .build();

        assertEquals(1, seedCalls.get());
        assertEquals(1, factoryCalls.get());
        assertEquals(resolvedSeed, factorySeed.get());
        assertEquals(resolvedSeed, session.setup().seed());
    }

    @Test
    void sessionUsesExistingAggregateDefaultsAndInjectedClock() {
        GameSession session = completeBuilder(new EasyLevel(2), roomyMaze(), 44L).build();

        assertEquals("session-1", session.id());
        assertEquals(START, session.startedAt());
        assertEquals(new Position(3, 2), session.hero().position());
        assertEquals(3, session.hero().lives());
        assertEquals(0, session.hero().gemsCollected());
        assertEquals(List.of(), session.gems());
        assertEquals(GameStatus.IN_PROGRESS, session.status());
        assertEquals(0, session.turn());
        assertTrue(session.endedAt().isEmpty());
    }

    @Test
    void builderRetainsTheSuppliedGameConfigForTheSessionGemSpawner() {
        GameConfig requestedConfig = new GameConfig(0.72, 1);

        GameSession session = new GameSessionBuilder(FIXED_CLOCK, () -> 1L,
                ignoredSeed -> new ZeroRandomSource())
                .withId("configured-session")
                .withPlayerName("Player")
                .withMaze(roomyMaze())
                .withLevel(new EasyLevel(2))
                .withSeed(22L)
                .withConfig(requestedConfig)
                .build();

        assertEquals(requestedConfig, session.config());
    }

    @Test
    void placesConfiguredEnemyCountOnUniqueLegalCellsInRowMajorCandidateOrder() {
        GameSession session = completeBuilder(new EasyLevel(4), roomyMaze(), 123L).build();

        assertEquals(4, session.enemies().size());
        assertEquals(List.of(1, 2, 3, 4), session.enemies().stream().map(Enemy::id).toList());

        List<Position> expectedCandidates = rowMajorEnemyCells(session.maze());
        assertEquals(expectedCandidates.subList(0, 4),
                session.enemies().stream().map(Enemy::position).toList());

        Set<Position> unique = new HashSet<>();
        for (Enemy enemy : session.enemies()) {
            assertTrue(session.maze().inBounds(enemy.position()));
            assertTrue(session.maze().typeAt(enemy.position()).isEnemyPassable());
            assertFalse(enemy.position().equals(session.hero().position()));
            assertTrue(unique.add(enemy.position()), "enemy positions must not overlap");
        }
    }

    @Test
    void usesOnePlacementDrawPerEnemyFromTheSingleSessionRandomSource() {
        AtomicInteger factoryCalls = new AtomicInteger();
        AtomicInteger placementDraws = new AtomicInteger();
        RandomSource placementRandom = new RandomSource() {
            @Override
            public double nextDouble() {
                return 0.0;
            }

            @Override
            public int nextInt(int bound) {
                placementDraws.incrementAndGet();
                return bound - 1;
            }
        };

        GameSession session = new GameSessionBuilder(FIXED_CLOCK, () -> 8L, seed -> {
            factoryCalls.incrementAndGet();
            return placementRandom;
        })
                .withId("draw-count")
                .withPlayerName("Player")
                .withMaze(roomyMaze())
                .withLevel(new EasyLevel(3))
                .withSeed(77L)
                .withConfig(GameConfig.DEFAULT)
                .build();

        assertEquals(1, factoryCalls.get());
        assertEquals(3, placementDraws.get());
        assertSame(placementRandom, session.random());
    }

    @Test
    void failsClearlyWhenMazeCannotFitConfiguredEnemyCount() {
        Maze noFloorCells = TestMazes.of("S#E");
        GameSessionBuilder builder = completeBuilder(new EasyLevel(2), noFloorCells, 5L);

        IllegalStateException error = assertThrows(IllegalStateException.class, builder::build);
        assertTrue(error.getMessage().contains("requires 2 enemies"));
        assertTrue(error.getMessage().contains("only 1 eligible enemy cells"));
    }

    @Test
    void createsTheCorrectFreshStrategyProductForEveryEnemy() throws ReflectiveOperationException {
        assertStrategyProducts(new EasyLevel(2), RandomWalkStrategy.class);
        assertStrategyProducts(new MediumLevel(3, 5), GreedyChaseStrategy.class);
        assertStrategyProducts(new HardLevel(4), ShortestPathChaseStrategy.class);
    }

    @Test
    void requestsOneStrategyPerEnemyAndRejectsANullStrategy() throws ReflectiveOperationException {
        AtomicInteger strategyCalls = new AtomicInteger();
        LevelDefinition recordingLevel = new LevelDefinition() {
            @Override
            public String id() {
                return "recording";
            }

            @Override
            public String displayName() {
                return "Recording";
            }

            @Override
            public int enemyCount() {
                return 3;
            }

            @Override
            public com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy createStrategy() {
                strategyCalls.incrementAndGet();
                return new com.alexu.cse223.labyrinth.support.FixedStrategy();
            }
        };

        GameSession session = completeBuilder(recordingLevel, roomyMaze(), 55L).build();
        assertEquals(3, session.enemies().size());
        assertEquals(3, strategyCalls.get());
        assertNotSame(strategyOf(session.enemies().get(0)), strategyOf(session.enemies().get(1)));

        LevelDefinition nullStrategyLevel = new LevelDefinition() {
            @Override
            public String id() {
                return "null-strategy";
            }

            @Override
            public String displayName() {
                return "Null Strategy";
            }

            @Override
            public int enemyCount() {
                return 2;
            }

            @Override
            public com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy createStrategy() {
                return null;
            }
        };
        assertThrows(NullPointerException.class,
                () -> completeBuilder(nullStrategyLevel, roomyMaze(), 55L).build());
    }

    @Test
    void equalSeedAndSetupProduceSamePlacementsButIndependentRandomSources() {
        var factory = new com.alexu.cse223.labyrinth.infrastructure.SeededRandomSourceFactory();
        GameSession first = new GameSessionBuilder(FIXED_CLOCK, () -> 999L, factory)
                .withId("first")
                .withPlayerName("Player")
                .withMaze(roomyMaze())
                .withLevel(new EasyLevel(3))
                .withSeed(2026L)
                .withConfig(GameConfig.DEFAULT)
                .build();
        GameSession second = new GameSessionBuilder(FIXED_CLOCK, () -> 111L, factory)
                .withId("second")
                .withPlayerName("Player")
                .withMaze(roomyMaze())
                .withLevel(new EasyLevel(3))
                .withSeed(2026L)
                .withConfig(GameConfig.DEFAULT)
                .build();

        assertEquals(first.enemies().stream().map(Enemy::position).toList(),
                second.enemies().stream().map(Enemy::position).toList());
        assertNotSame(first.random(), second.random());
        assertEquals(first.random().nextInt(100_000), second.random().nextInt(100_000));
    }

    @Test
    void aBuilderCanBuildOnlyOneSessionAndCannotBeReconfiguredAfterward() {
        GameSessionBuilder builder = completeBuilder(new EasyLevel(2), roomyMaze(), 123L);
        builder.build();

        assertThrows(IllegalStateException.class, builder::build);
        assertThrows(IllegalStateException.class, () -> builder.withPlayerName("Another Player"));
    }

    private static void assertStrategyProducts(LevelDefinition level, Class<?> expectedType)
            throws ReflectiveOperationException {
        GameSession session = completeBuilder(level, roomyMaze(), 987L).build();
        assertEquals(level.enemyCount(), session.enemies().size());
        List<Object> strategies = new ArrayList<>();
        for (Enemy enemy : session.enemies()) {
            Object strategy = strategyOf(enemy);
            assertEquals(expectedType, strategy.getClass());
            strategies.add(strategy);
        }
        assertEquals(strategies.size(), new HashSet<>(strategies).size());
    }

    private static Object strategyOf(Enemy enemy) throws ReflectiveOperationException {
        Field field = Enemy.class.getDeclaredField("strategy");
        field.setAccessible(true);
        return field.get(enemy);
    }

    private static GameSessionBuilder completeBuilder(LevelDefinition level, Maze maze, long seed) {
        return new GameSessionBuilder(FIXED_CLOCK, () -> -99L,
                ignoredSeed -> new ZeroRandomSource())
                .withId("session-1")
                .withPlayerName("Anas")
                .withMaze(maze)
                .withLevel(level)
                .withSeed(seed)
                .withConfig(GameConfig.DEFAULT);
    }

    private static Maze roomyMaze() {
        return TestMazes.of(
                "........",
                "........",
                "...S....",
                "........",
                "........",
                "........",
                "........",
                ".......E");
    }

    private static List<Position> rowMajorEnemyCells(Maze maze) {
        List<Position> cells = new ArrayList<>();
        for (int y = 0; y < maze.height(); y++) {
            for (int x = 0; x < maze.width(); x++) {
                Position position = new Position(x, y);
                if (!position.equals(maze.entrance()) && maze.typeAt(position).isEnemyPassable()) {
                    cells.add(position);
                }
            }
        }
        return cells;
    }

    private static final class ZeroRandomSource implements RandomSource {
        @Override
        public double nextDouble() {
            return 0.0;
        }

        @Override
        public int nextInt(int bound) {
            if (bound <= 0) {
                throw new IllegalArgumentException("bound must be positive");
            }
            return 0;
        }
    }
}
