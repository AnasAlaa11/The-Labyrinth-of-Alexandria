package com.alexu.cse223.labyrinth.config;

import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import com.alexu.cse223.labyrinth.domain.engine.GameEngine;
import com.alexu.cse223.labyrinth.domain.events.EventPublisher;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.port.GameRepository;
import com.alexu.cse223.labyrinth.domain.strategy.LevelRegistry;
import com.alexu.cse223.labyrinth.facade.GameFacade;
import com.alexu.cse223.labyrinth.infrastructure.GameRegistry;
import com.alexu.cse223.labyrinth.observer.HudProjector;
import java.time.Clock;
import java.util.function.Supplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MazeCatalogueConfiguration {

    @Bean
    public GameRegistry gameRegistry() {
        return GameRegistry.getInstance();
    }

    @Bean
    public MazeCatalogue mazeCatalogue(GameRegistry gameRegistry) {
        return gameRegistry.mazeCatalogue();
    }

    @Bean
    public HudProjector hudProjector(
            MazeCatalogue mazeCatalogue,
            EventPublisher eventPublisher) {
        HudProjector projector = new HudProjector(mazeId -> mazeCatalogue.find(mazeId)
                .orElseThrow(() -> new IllegalStateException("maze '" + mazeId + "' was not found")));
        eventPublisher.subscribe(projector);
        return projector;
    }

    @Bean
    public GameFacade gameFacade(
            MazeCatalogue mazeCatalogue,
            LevelRegistry levelRegistry,
            GameRepository gameRepository,
            Supplier<GameSessionBuilder> sessionBuilderSupplier,
            GameConfig gameConfig,
            GameEngine gameEngine,
            Clock clock,
            EventPublisher eventPublisher,
            HudProjector hudProjector) {
        return new GameFacade(
                mazeCatalogue, levelRegistry, gameRepository, sessionBuilderSupplier,
                gameConfig, gameEngine, clock, eventPublisher, hudProjector);
    }
}
