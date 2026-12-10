package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.port.GameRepository;
import com.alexu.cse223.labyrinth.domain.strategy.EasyLevel;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.lang.reflect.Modifier;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class GameRegistryTest {

    @Autowired
    private GameRegistry gameRegistry;

    @Autowired
    private MazeCatalogue mazeCatalogue;

    @Autowired
    private GameRepository gameRepository;

    @Test
    void usesOnePrivatelyConstructedRegistryForSessionsAndMazeCatalogue() throws Exception {
        assertTrue(Modifier.isPrivate(GameRegistry.class.getDeclaredConstructor().getModifiers()));
        assertSame(mazeCatalogue, gameRegistry.mazeCatalogue());
        assertSame(gameRegistry, gameRepository);

        var instances = IntStream.range(0, 64)
                .parallel()
                .mapToObj(index -> GameRegistry.getInstance())
                .toList();
        assertTrue(instances.stream().allMatch(instance -> instance == gameRegistry));
        assertSame(gameRegistry, GameRegistry.getInstance());
    }

    @Test
    void repositorySupportsSaveFindReplaceAndDeleteById() {
        String id = "repository-" + UUID.randomUUID();
        GameSession initial = session(id, "Initial player");

        gameRepository.save(initial);
        assertSame(initial, gameRepository.findById(id).orElseThrow());
        assertThrows(IllegalStateException.class, () -> gameRepository.save(initial));

        GameSession replacement = session(id, "Replacement player");
        assertTrue(gameRepository.replace(replacement));
        assertSame(replacement, gameRepository.findById(id).orElseThrow());
        assertFalse(gameRepository.replace(session("missing-" + UUID.randomUUID(), "Nobody")));

        assertSame(replacement, gameRepository.deleteById(id).orElseThrow());
        assertTrue(gameRepository.findById(id).isEmpty());
        assertTrue(gameRepository.deleteById(id).isEmpty());
        assertTrue(gameRepository.findById(null).isEmpty());
    }

    @Test
    void concurrentSaveAttemptsForOneIdHaveExactlyOneWinner() {
        String id = "collision-" + UUID.randomUUID();
        var candidates = IntStream.range(0, 24)
                .mapToObj(index -> session(id, "Player " + index))
                .toList();
        AtomicInteger saved = new AtomicInteger();

        candidates.parallelStream().forEach(candidate -> {
            try {
                gameRepository.save(candidate);
                saved.incrementAndGet();
            } catch (IllegalStateException expectedCollision) {
                // putIfAbsent guarantees that only one session owns a given ID.
            }
        });

        assertEquals(1, saved.get());
        assertTrue(gameRepository.findById(id).isPresent());
        gameRepository.deleteById(id);
    }

    private static GameSession session(String id, String playerName) {
        return new GameSessionBuilder(
                Clock.fixed(Instant.parse("2026-12-09T00:00:00Z"), ZoneOffset.UTC),
                () -> 7L,
                new SeededRandomSourceFactory())
                .withId(id)
                .withPlayerName(playerName)
                .withMaze(TestMazes.of(
                        "########",
                        "#S.....#",
                        "#......#",
                        "#......#",
                        "#......#",
                        "#......#",
                        "#.....E#",
                        "########"))
                .withLevel(new EasyLevel(2))
                .withSeed(42L)
                .withConfig(GameConfig.DEFAULT)
                .build();
    }
}
