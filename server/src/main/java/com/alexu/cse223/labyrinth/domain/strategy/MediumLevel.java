package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Factory Method creator for the Medium level; creates radius-configured greedy chase movement. */
@Component
public final class MediumLevel extends AbstractLevel {

    private final int sensingRadius;

    /**
     * Creates the Medium level using the configured enemy count and sensing radius.
     *
     * @param enemyCount configured count from {@code labyrinth.level.medium.enemy-count}
     * @param sensingRadius Manhattan sensing radius from
     *                      {@code labyrinth.strategy.medium.sensing-radius}
     * @throws IllegalArgumentException if the sensing radius is negative
     */
    public MediumLevel(
            @Value("${labyrinth.level.medium.enemy-count}") int enemyCount,
            @Value("${labyrinth.strategy.medium.sensing-radius}") int sensingRadius) {
        super("medium", "Medium", enemyCount);
        if (sensingRadius < 0) {
            throw new IllegalArgumentException("medium sensing radius must be non-negative");
        }
        this.sensingRadius = sensingRadius;
    }

    /** {@inheritDoc} */
    @Override
    public EnemyMovementStrategy createStrategy() {
        return new GreedyChaseStrategy(sensingRadius);
    }
}
