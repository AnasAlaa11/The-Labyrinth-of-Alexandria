package com.alexu.cse223.labyrinth.domain.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;
import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LevelDefinitionsTest {

    @Test
    void easyLevelExposesStableMetadataAndCreatesFreshRandomWalkStrategies() {
        EasyLevel level = new EasyLevel(2);

        assertEquals("easy", level.id());
        assertEquals("Easy", level.displayName());
        assertEquals(2, level.enemyCount());
        assertInstanceOf(RandomWalkStrategy.class, level.createStrategy());
        assertFresh(level.createStrategy(), level.createStrategy());
    }

    @Test
    void mediumLevelCreatesFreshGreedyStrategiesWithItsConfiguredRadius() {
        MediumLevel level = new MediumLevel(3, 5);

        assertEquals("medium", level.id());
        assertEquals("Medium", level.displayName());
        assertEquals(3, level.enemyCount());
        assertInstanceOf(GreedyChaseStrategy.class, level.createStrategy());
        assertFresh(level.createStrategy(), level.createStrategy());
    }

    @Test
    void mediumFactoryPassesItsConfiguredRadiusToTheGreedyStrategy() {
        ScriptedRandom inRangeRandom = new ScriptedRandom();
        MovementContext inRangeContext = context(inRangeRandom);
        Position chasingMove = new MediumLevel(3, 5).createStrategy().nextPosition(inRangeContext);
        assertEquals(new Position(4, 3), chasingMove);
        assertEquals(0, inRangeRandom.draws, "an in-range chase does not draw randomness");

        ScriptedRandom outOfRangeRandom = new ScriptedRandom().ints(0);
        MovementContext outOfRangeContext = context(outOfRangeRandom);
        Position randomMove = new MediumLevel(3, 1).createStrategy().nextPosition(outOfRangeContext);
        assertEquals(new Position(3, 2), randomMove);
        assertEquals(1, outOfRangeRandom.draws, "outside the configured radius the strategy wanders");
    }

    @Test
    void hardLevelCreatesFreshShortestPathStrategies() {
        HardLevel level = new HardLevel(4);

        assertEquals("hard", level.id());
        assertEquals("Hard", level.displayName());
        assertEquals(4, level.enemyCount());
        assertInstanceOf(ShortestPathChaseStrategy.class, level.createStrategy());
        assertFresh(level.createStrategy(), level.createStrategy());
    }

    @Test
    void concreteLevelsRejectEnemyCountsBelowTheRequiredMinimum() {
        assertThrows(IllegalArgumentException.class, () -> new EasyLevel(1));
        assertThrows(IllegalArgumentException.class, () -> new MediumLevel(1, 5));
        assertThrows(IllegalArgumentException.class, () -> new HardLevel(0));
    }

    @Test
    void mediumLevelRejectsNegativeSensingRadiusAtConstruction() {
        assertThrows(IllegalArgumentException.class, () -> new MediumLevel(3, -1));
    }

    @Test
    void abstractLevelValidatesItsSharedMetadata() {
        assertThrows(IllegalArgumentException.class, () -> new MinimalLevel(" ", "Level", 2));
        assertThrows(IllegalArgumentException.class, () -> new MinimalLevel("UPPER", "Level", 2));
        assertThrows(IllegalArgumentException.class, () -> new MinimalLevel("valid", "  ", 2));
        assertThrows(IllegalArgumentException.class, () -> new MinimalLevel("valid", "Level", 1));
    }

    private static MovementContext context(ScriptedRandom random) {
        return new MovementContext(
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
                Set.of(),
                random);
    }

    private static void assertFresh(EnemyMovementStrategy first, EnemyMovementStrategy second) {
        assertNotSame(first, second, "each Factory Method call must return a new Strategy instance");
    }

    private static final class MinimalLevel extends AbstractLevel {

        private MinimalLevel(String id, String displayName, int enemyCount) {
            super(id, displayName, enemyCount);
        }

        @Override
        public EnemyMovementStrategy createStrategy() {
            return context -> context.self();
        }
    }
}
