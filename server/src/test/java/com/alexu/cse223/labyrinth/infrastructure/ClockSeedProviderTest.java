package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ClockSeedProviderTest {

    @Test
    void nextSeedUsesClockOnFirstCallAndAdvancesWhenClockDoesNotMove() {
        Instant instant = Instant.parse("2026-12-04T11:30:00.123Z");
        Clock fixedClock = Clock.fixed(instant, ZoneOffset.UTC);
        ClockSeedProvider provider = new ClockSeedProvider(fixedClock);

        long first = provider.nextSeed();
        assertEquals(instant.toEpochMilli(), first);
        assertEquals(first + 1, provider.nextSeed());
        assertEquals(first + 2, provider.nextSeed());
    }

    @Test
    void nextSeedDoesNotMoveBackwardsWhenClockMovesBackwards() {
        AtomicLong clockMillis = new AtomicLong(2_000L);
        Clock mutableClock = new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return Instant.ofEpochMilli(clockMillis.get());
            }

            @Override
            public long millis() {
                return clockMillis.get();
            }
        };
        ClockSeedProvider provider = new ClockSeedProvider(mutableClock);

        long first = provider.nextSeed();
        clockMillis.set(1_000L);
        long second = provider.nextSeed();

        assertEquals(2_000L, first);
        assertEquals(2_001L, second);
        assertTrue(second > first);
        assertNotEquals(first, second);
    }

    @Test
    void concurrentRequestsReceiveDistinctSeeds() throws Exception {
        ClockSeedProvider provider = new ClockSeedProvider(
                Clock.fixed(Instant.parse("2026-12-04T11:30:00Z"), ZoneOffset.UTC));
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            Set<Long> seeds = ConcurrentHashMap.newKeySet();
            var tasks = IntStream.range(0, 100)
                    .mapToObj(ignored -> executor.submit(() -> seeds.add(provider.nextSeed())))
                    .toList();
            for (Future<Boolean> task : tasks) {
                assertTrue(task.get());
            }
            assertEquals(100, seeds.size());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void constructorRejectsANullClock() {
        assertThrows(NullPointerException.class, () -> new ClockSeedProvider(null));
    }
}
