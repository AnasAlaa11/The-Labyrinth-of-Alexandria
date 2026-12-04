package com.alexu.cse223.labyrinth.domain.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Verifies real Spring component discovery and constructor-injected level configuration. */
@SpringBootTest(properties = {
        "labyrinth.level.easy.enemy-count=5",
        "labyrinth.level.medium.enemy-count=6",
        "labyrinth.level.hard.enemy-count=7",
        "labyrinth.strategy.medium.sensing-radius=1"
})
class LevelRegistryComponentScanTest {

    @Autowired
    private LevelRegistry registry;

    @Test
    void componentScanFindsTheThreeProductionLevelsAndTheTestOnlyFourthLevel() {
        assertEquals(4, registry.all().size());
        assertEquals(5, registry.find("easy").orElseThrow().enemyCount());
        assertEquals(6, registry.find("medium").orElseThrow().enemyCount());
        assertEquals(7, registry.find("hard").orElseThrow().enemyCount());
        assertTrue(registry.find("nightmare").isPresent());
    }

    @Test
    void mediumStrategyReceivesItsConfiguredRadiusThroughConstructorInjection() {
        var strategy = registry.find("medium").orElseThrow().createStrategy();
        assertInstanceOf(GreedyChaseStrategy.class, strategy);

        ScriptedRandom random = new ScriptedRandom().ints(0);
        MovementContext context = new MovementContext(
                new Position(3, 3),
                new Position(5, 3),
                TestMazes.of(
                        "########",
                        "#S.....#",
                        "#......#",
                        "#......#",
                        "#......#",
                        "#......#",
                        "#.....E#",
                        "########"),
                java.util.Set.of(),
                random);

        // Distance is two: radius=1 means random-walk fallback (UP is first legal move).
        assertEquals(new Position(3, 2), strategy.nextPosition(context));
        assertEquals(1, random.draws);
    }
}
