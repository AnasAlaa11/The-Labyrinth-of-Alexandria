package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import com.alexu.cse223.labyrinth.domain.port.GameRepository;
import java.lang.reflect.Modifier;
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
}
