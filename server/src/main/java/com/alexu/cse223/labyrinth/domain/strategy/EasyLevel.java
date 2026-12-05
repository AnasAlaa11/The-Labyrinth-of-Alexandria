package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Factory Method creator for the Easy level; creates random-walk enemy movement. */
@Component
public final class EasyLevel extends AbstractLevel {

    /**
     * Creates the Easy level using its configured enemy count.
     *
     * @param enemyCount configured count from {@code labyrinth.level.easy.enemy-count}
     */
    public EasyLevel(@Value("${labyrinth.level.easy.enemy-count}") int enemyCount) {
        super("easy", "Easy", enemyCount);
    }

    /** {@inheritDoc} */
    @Override
    public EnemyMovementStrategy createStrategy() {
        return new RandomWalkStrategy();
    }
}
