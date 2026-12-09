package com.alexu.cse223.labyrinth.infrastructure;

import com.alexu.cse223.labyrinth.config.RandomnessConfiguration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.strategy.EasyLevel;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class GameSessionBuilderSupplierTest {

    @Test
    void freshBuildersUseDistinctOmittedSeedsEvenWhenTheClockDoesNotAdvance() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-04T11:30:00.123Z"), ZoneOffset.UTC);
        ClockSeedProvider seedProvider = new ClockSeedProvider(fixedClock);
        SeededRandomSourceFactory randomFactory = new SeededRandomSourceFactory();

        GameSession first = new GameSessionBuilder(fixedClock, seedProvider, randomFactory)
                .withId("same-tick-1")
                .withPlayerName("Player")
                .withMaze(TestMazes.of("S...", "....", "...E"))
                .withLevel(new EasyLevel(2))
                .withConfig(GameConfig.DEFAULT)
                .build();
        GameSession second = new GameSessionBuilder(fixedClock, seedProvider, randomFactory)
                .withId("same-tick-2")
                .withPlayerName("Player")
                .withMaze(TestMazes.of("S...", "....", "...E"))
                .withLevel(new EasyLevel(2))
                .withConfig(GameConfig.DEFAULT)
                .build();

        assertNotEquals(first.setup().seed(), second.setup().seed());
        assertEquals(first.setup().seed() + 1, second.setup().seed());
    }

    @Test
    @SuppressWarnings("unchecked")
    void supplierReturnsAFreshBuilderForEveryCallAndDoesNotLeakRequestValues() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(RandomnessConfiguration.class)) {
            Supplier<GameSessionBuilder> supplier =
                    (Supplier<GameSessionBuilder>) context.getBean("sessionBuilderSupplier");

            GameSessionBuilder firstBuilder = supplier.get();
            GameSessionBuilder secondBuilder = supplier.get();
            assertNotSame(firstBuilder, secondBuilder);

            GameSession first = firstBuilder
                    .withId("first-id")
                    .withPlayerName("First Player")
                    .withMaze(TestMazes.of("S...", "....", "...E"))
                    .withLevel(new EasyLevel(2))
                    .withSeed(101L)
                    .withConfig(GameConfig.DEFAULT)
                    .build();
            GameSession second = secondBuilder
                    .withId("second-id")
                    .withPlayerName("Second Player")
                    .withMaze(TestMazes.of("S.....", "......", ".....E"))
                    .withLevel(new EasyLevel(3))
                    // No seed is set on this fresh builder; the first request's seed must not leak.
                    .withConfig(new GameConfig(0.25, 1))
                    .build();

            assertEquals("first-id", first.id());
            assertEquals("First Player", first.setup().playerName());
            assertEquals("test", first.setup().mazeId());
            assertEquals("easy", first.setup().levelId());
            assertEquals(101L, first.setup().seed());
            assertEquals(2, first.enemies().size());

            assertEquals("second-id", second.id());
            assertEquals("Second Player", second.setup().playerName());
            assertEquals("test", second.setup().mazeId());
            assertEquals("easy", second.setup().levelId());
            org.junit.jupiter.api.Assertions.assertNotEquals(101L, second.setup().seed());
            assertEquals(3, second.enemies().size());
            assertNotSame(first.random(), second.random());
        }
    }
}
