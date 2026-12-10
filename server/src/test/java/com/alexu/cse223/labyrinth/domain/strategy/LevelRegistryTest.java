package com.alexu.cse223.labyrinth.domain.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LevelRegistryTest {

    @Test
    void resolvesEachRequiredLevelByExactStableId() {
        LevelRegistry registry = requiredLevels();

        assertTrue(registry.find("easy").isPresent());
        assertTrue(registry.find("medium").isPresent());
        assertTrue(registry.find("hard").isPresent());
        assertEquals("Easy", registry.find("easy").orElseThrow().displayName());
        assertEquals("Medium", registry.find("medium").orElseThrow().displayName());
        assertEquals("Hard", registry.find("hard").orElseThrow().displayName());
    }

    @Test
    void unknownNullOrWrongCaseIdsReturnEmpty() {
        LevelRegistry registry = requiredLevels();

        assertTrue(registry.find("nightmare").isEmpty());
        assertTrue(registry.find("Easy").isEmpty());
        assertTrue(registry.find(null).isEmpty());
    }

    @Test
    void allReturnsEveryRegistrationInDeterministicIdOrder() {
        LevelRegistry registry = registryWithFourthLevel();

        assertEquals(List.of("easy", "hard", "medium", "nightmare"),
                registry.all().stream().map(LevelDefinition::id).toList());
    }

    @Test
    void duplicateIdsFailDuringRegistryConstructionWithTheOffendingId() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new LevelRegistry(List.of(new EasyLevel(2), new DuplicateEasyLevel())));

        assertTrue(error.getMessage().contains("easy"));
        assertTrue(error.getMessage().contains("Duplicate level ID"));
    }

    @Test
    void registryRejectsUppercaseAndPaddedIdentifiers() {
        assertThrows(IllegalStateException.class,
                () -> new LevelRegistry(List.of(new InvalidIdentifierLevel("Nightmare"))));
        assertThrows(IllegalStateException.class,
                () -> new LevelRegistry(List.of(new InvalidIdentifierLevel(" "))));
        assertThrows(IllegalStateException.class,
                () -> new LevelRegistry(List.of(new InvalidIdentifierLevel(null))));
        assertThrows(IllegalStateException.class,
                () -> new LevelRegistry(List.of(new InvalidIdentifierLevel(" nightmare"))));
    }

    @Test
    void registryRejectsAThirdPartyDefinitionWithFewerThanTwoEnemies() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new LevelRegistry(List.of(new InvalidEnemyCountLevel())));

        assertTrue(error.getMessage().contains("at least two enemies"));
    }

    @Test
    void registrySnapshotsItsInputAndDoesNotExposeMutableCollections() {
        List<LevelDefinition> source = new ArrayList<>(List.of(
                new EasyLevel(2), new MediumLevel(3, 5), new HardLevel(4)));
        LevelRegistry registry = new LevelRegistry(source);
        source.clear();

        assertEquals(3, registry.all().size(), "later caller changes must not affect the registry");
        assertThrows(UnsupportedOperationException.class,
                () -> registry.all().add(new FourthLevelFixture()));
        assertFalse(registry.find("easy").isEmpty());
    }

    @Test
    void fourthLevelIsResolvedWithoutChangingRegistryOrExistingLevelClasses() {
        LevelRegistry registry = registryWithFourthLevel();

        LevelDefinition fourth = registry.find("nightmare").orElseThrow();
        assertEquals("Nightmare (test fixture)", fourth.displayName());
        assertEquals(2, fourth.enemyCount());
        assertTrue(registry.all().stream().anyMatch(level -> level.id().equals("nightmare")));
    }

    private static LevelRegistry requiredLevels() {
        return new LevelRegistry(List.of(new EasyLevel(2), new MediumLevel(3, 5), new HardLevel(4)));
    }

    private static LevelRegistry registryWithFourthLevel() {
        return new LevelRegistry(List.of(
                new EasyLevel(2), new MediumLevel(3, 5), new HardLevel(4), new FourthLevelFixture()));
    }

    private static final class InvalidEnemyCountLevel implements LevelDefinition {

        @Override
        public String id() {
            return "invalid";
        }

        @Override
        public String displayName() {
            return "Invalid";
        }

        @Override
        public int enemyCount() {
            return 1;
        }

        @Override
        public com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy createStrategy() {
            return context -> context.self();
        }
    }

    private static final class InvalidIdentifierLevel implements LevelDefinition {

        private final String id;

        private InvalidIdentifierLevel(String id) {
            this.id = id;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public String displayName() {
            return "Invalid identifier";
        }

        @Override
        public int enemyCount() {
            return 2;
        }

        @Override
        public com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy createStrategy() {
            return context -> context.self();
        }
    }

    private static final class DuplicateEasyLevel extends AbstractLevel {

        private DuplicateEasyLevel() {
            super("easy", "Duplicate Easy", 2);
        }

        @Override
        public com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy createStrategy() {
            return context -> context.self();
        }
    }
}
