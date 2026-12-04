package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;

import java.util.Locale;
import java.util.Objects;

/**
 * Shared immutable metadata and validation for concrete level Factory Method creators.
 *
 * <p>This abstraction has no dependency on a game session, maze, application service, or UI. Concrete
 * levels own only the decision about which {@code EnemyMovementStrategy} product to create.</p>
 */
public abstract class AbstractLevel implements LevelDefinition {

    private final String id;
    private final String displayName;
    private final int enemyCount;

    /**
     * Creates a level definition after validating its stable metadata.
     *
     * @param id stable lower-case level identifier
     * @param displayName non-blank user-facing name
     * @param enemyCount configured enemy count; must be at least two
     * @throws NullPointerException if {@code id} or {@code displayName} is null
     * @throws IllegalArgumentException if the identifier is blank, padded, or not lower-case,
     *                                  the display name is blank, or fewer than two enemies are configured
     */
    protected AbstractLevel(String id, String displayName, int enemyCount) {
        this.id = Objects.requireNonNull(id, "id");
        if (id.isBlank() || !id.equals(id.strip()) || !id.equals(id.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("level id must be non-blank, unpadded, and lower-case");
        }

        String checkedDisplayName = Objects.requireNonNull(displayName, "displayName").strip();
        if (checkedDisplayName.isBlank()) {
            throw new IllegalArgumentException("displayName must not be blank");
        }
        if (enemyCount < 2) {
            throw new IllegalArgumentException("enemyCount must be at least two");
        }

        this.displayName = checkedDisplayName;
        this.enemyCount = enemyCount;
    }

    /** {@inheritDoc} */
    @Override
    public final String id() {
        return id;
    }

    /** {@inheritDoc} */
    @Override
    public final String displayName() {
        return displayName;
    }

    /** {@inheritDoc} */
    @Override
    public final int enemyCount() {
        return enemyCount;
    }

    /**
     * Creates the level-specific movement Strategy product.
     *
     * @return a fresh concrete {@code EnemyMovementStrategy}
     */
    @Override
    public abstract EnemyMovementStrategy createStrategy();
}
