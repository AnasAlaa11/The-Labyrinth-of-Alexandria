package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;

/**
 * Factory Method creator contract for a selectable game level.
 *
 * <p>Level identifiers are stable, lower-case strings. Each creator supplies the number of enemies
 * for its level and creates the movement Strategy used by those enemies.</p>
 */
public interface LevelDefinition {

    /**
     * Returns the stable, lower-case identifier used by clients and the level registry.
     *
     * @return the level identifier
     */
    String id();

    /**
     * Returns the human-readable level name.
     *
     * @return the display name
     */
    String displayName();

    /**
     * Returns how many enemies a session using this level should create.
     *
     * @return a count of at least two
     */
    int enemyCount();

    /**
     * Creates the movement Strategy product for this level.
     *
     * @return a fresh Strategy instance for the level
     */
    EnemyMovementStrategy createStrategy();
}
