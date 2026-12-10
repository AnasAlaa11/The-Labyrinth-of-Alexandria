package com.alexu.cse223.labyrinth.domain.strategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Resolves level creators registered through dependency injection.
 *
 * <p>The composition root supplies every {@link LevelDefinition} registration as a constructor list.
 * The registry snapshots that collection, rejects invalid or duplicate registrations during initialization,
 * and keeps the public catalogue in deterministic identifier order.</p>
 */
public final class LevelRegistry {

    private final Map<String, LevelDefinition> levelsById;
    private final List<LevelDefinition> orderedLevels;

    /**
     * Builds the registry from all discovered level definitions.
     *
     * @param levels level creator registrations supplied by dependency injection
     * @throws NullPointerException if the registration list is null
     * @throws IllegalStateException if a registration is null, has invalid metadata, or duplicates an ID
     */
    public LevelRegistry(List<LevelDefinition> levels) {
        Objects.requireNonNull(levels, "levels");
        Map<String, LevelDefinition> indexed = new TreeMap<>();
        for (LevelDefinition level : new ArrayList<>(levels)) {
            if (level == null) {
                throw new IllegalStateException("Level registry cannot contain a null definition");
            }

            String id = level.id();
            if (id == null || id.isBlank() || !id.equals(id.strip())
                    || !id.equals(id.toLowerCase(Locale.ROOT))) {
                throw new IllegalStateException("Invalid level ID registered by "
                        + level.getClass().getName() + ": '" + id + "'");
            }
            if (level.displayName() == null || level.displayName().isBlank()) {
                throw new IllegalStateException("Level '" + id + "' must have a non-blank display name");
            }
            if (level.enemyCount() < 2) {
                throw new IllegalStateException("Level '" + id + "' must configure at least two enemies");
            }

            LevelDefinition previous = indexed.putIfAbsent(id, level);
            if (previous != null) {
                throw new IllegalStateException("Duplicate level ID '" + id + "' registered by "
                        + previous.getClass().getName() + " and " + level.getClass().getName());
            }
        }

        this.levelsById = Map.copyOf(indexed);
        this.orderedLevels = List.copyOf(indexed.values());
    }

    /**
     * Finds a level by its exact, lower-case ID. IDs are not trimmed or case-normalized.
     *
     * @param id exact level ID
     * @return the matching definition, or empty when the ID is null or unknown
     */
    public Optional<LevelDefinition> find(String id) {
        return Optional.ofNullable(id == null ? null : levelsById.get(id));
    }

    /**
     * Returns the complete level catalogue sorted by ID.
     *
     * @return an immutable snapshot in deterministic order
     */
    public List<LevelDefinition> all() {
        return orderedLevels;
    }
}
