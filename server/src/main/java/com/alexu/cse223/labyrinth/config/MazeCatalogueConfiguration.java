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

    /**
     * Exposes the explicit process-wide registry as a Spring bean.
     * @return singleton holding live sessions and the loaded maze catalogue
     */
    @Bean
    public GameRegistry gameRegistry() {
        return GameRegistry.getInstance();
    }

    /**
     * Exposes the immutable catalogue owned by the process-wide registry.
     * @param gameRegistry registry initialized with the shipped maze sources
     * @return catalogue used by the facade and HUD projector
     */
    @Bean
    public MazeCatalogue mazeCatalogue(GameRegistry gameRegistry) {
        return gameRegistry.mazeCatalogue();
    }

    /**
     * Creates and subscribes the event-fed HUD projection observer.
     * @param mazeCatalogue validated topology used for compass calculations
     * @param eventPublisher subject that delivers domain events
     * @return observer that maintains a projection for each live game
     */
    @Bean
    public HudProjector hudProjector(
            MazeCatalogue mazeCatalogue,
            EventPublisher eventPublisher) {
        HudProjector projector = new HudProjector(mazeId -> mazeCatalogue.find(mazeId)
                .orElseThrow(() -> new IllegalStateException("maze '" + mazeId + "' was not found")));
        eventPublisher.subscribe(projector);
        return projector;
    }

    /**
     * Wires the REST-facing facade to the domain, repository and event projection.
     * @param mazeCatalogue loaded maze catalogue
     * @param levelRegistry selectable difficulty definitions
     * @param gameRepository live game storage
     * @param sessionBuilderSupplier supplier of fresh one-use session builders
     * @param gameConfig configured gem-spawn rules
     * @param gameEngine turn engine
     * @param clock time source for score snapshots
     * @param eventPublisher publisher used for lifecycle events
     * @param hudProjector observer-maintained HUD projection
     * @return application facade used by REST controllers
     */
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
