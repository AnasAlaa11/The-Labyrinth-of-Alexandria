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

    @Bean
    public EventPublisher eventPublisher() {
        return new SimpleEventBus();
    }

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
