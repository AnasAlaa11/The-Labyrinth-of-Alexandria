package com.alexu.cse223.labyrinth.config;

import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import com.alexu.cse223.labyrinth.domain.creation.MazeValidator;
import com.alexu.cse223.labyrinth.domain.engine.GameEngine;
import com.alexu.cse223.labyrinth.domain.events.EventPublisher;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.port.GameRepository;
import com.alexu.cse223.labyrinth.domain.strategy.LevelRegistry;
import com.alexu.cse223.labyrinth.facade.GameFacade;
import com.alexu.cse223.labyrinth.infrastructure.JsonMazeAdapter;
import com.alexu.cse223.labyrinth.infrastructure.LegacyTextMazeAdapter;
import java.time.Clock;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MazeCatalogueConfiguration {

    @Bean
    public MazeCatalogue mazeCatalogue() {
        return new MazeCatalogue(
                List.of(
                        new JsonMazeAdapter("mazes/maze-01.json"),
                        new LegacyTextMazeAdapter("mazes/maze-02.txt")),
                new MazeValidator());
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
            EventPublisher eventPublisher) {
        return new GameFacade(
                mazeCatalogue, levelRegistry, gameRepository, sessionBuilderSupplier,
                gameConfig, gameEngine, clock, eventPublisher);
    }
}
