package com.alexu.cse223.labyrinth.config;

import com.alexu.cse223.labyrinth.domain.engine.CellEffectRegistry;
import com.alexu.cse223.labyrinth.domain.engine.CollisionResolver;
import com.alexu.cse223.labyrinth.domain.engine.GameEngine;
import com.alexu.cse223.labyrinth.domain.engine.ProbabilisticGemSpawner;
import com.alexu.cse223.labyrinth.domain.events.EventPublisher;
import com.alexu.cse223.labyrinth.domain.events.SimpleEventBus;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GameEngineConfiguration {

    /** Creates the synchronous event publisher shared by the engine and its observers. */
    @Bean
    public EventPublisher eventPublisher() {
        return new SimpleEventBus();
    }

    /**
     * Wires the engine's default effects, gem spawner, collision rule, event publisher and clock.
     * @param eventPublisher subject that notifies registered domain observers
     * @param clock time source used when a game ends
     * @return engine configured with the application's default turn rules
     */
    @Bean
    public GameEngine gameEngine(EventPublisher eventPublisher, Clock clock) {
        return new GameEngine(
                CellEffectRegistry.withDefaults(),
                new ProbabilisticGemSpawner(),
                new CollisionResolver(),
                eventPublisher,
                clock);
    }
}
