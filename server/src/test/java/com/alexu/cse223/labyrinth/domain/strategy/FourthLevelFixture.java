package com.alexu.cse223.labyrinth.domain.strategy;

import com.alexu.cse223.labyrinth.domain.model.EnemyMovementStrategy;
import org.springframework.stereotype.Component;

/**
 * Test-only fourth level proving that component scanning can register a new creator without changing
 * the production registry or any existing level class.
 */
@Component
public final class FourthLevelFixture extends AbstractLevel {

    public FourthLevelFixture() {
        super("nightmare", "Nightmare (test fixture)", 2);
    }

    @Override
    public EnemyMovementStrategy createStrategy() {
        return context -> context.self();
    }
}
