package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;

/** Factory Method creator for the Hard level; creates shortest-path chase movement. */
public final class HardLevel extends AbstractLevel {

    /**
     * Creates the Hard level using its configured enemy count.
     *
     * @param enemyCount configured count from {@code labyrinth.level.hard.enemy-count}
     */
    public HardLevel(int enemyCount) {
        super("hard", "Hard", enemyCount);
    }

    /** {@inheritDoc} */
    @Override
    public EnemyMovementStrategy createStrategy() {
        return new ShortestPathChaseStrategy();
    }
}
