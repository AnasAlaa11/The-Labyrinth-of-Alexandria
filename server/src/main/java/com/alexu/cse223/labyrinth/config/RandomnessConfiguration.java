package com.alexu.cse223.labyrinth.config;

import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.port.RandomSourceFactory;
import com.alexu.cse223.labyrinth.domain.port.SeedProvider;
import com.alexu.cse223.labyrinth.infrastructure.ClockSeedProvider;
import com.alexu.cse223.labyrinth.infrastructure.SeededRandomSourceFactory;
import java.time.Clock;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Spring composition-root wiring for the game's clock and deterministic randomness adapters. */
@Configuration(proxyBeanMethods = false)
public class RandomnessConfiguration {

    /**
     * Exposes one UTC clock for infrastructure that needs wall-clock time or an omitted seed.
     *
     * @return the application clock
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * Exposes the seeded random-source factory for per-session injection.
     *
     * @return a factory that creates a fresh source for each seed
     */
    @Bean
    public RandomSourceFactory randomSourceFactory() {
        return new SeededRandomSourceFactory();
    }

    /**
     * Exposes the seed provider using the same injected clock used by the application.
     *
     * @param clock the application clock
     * @return the provider for omitted game seeds
     */
    @Bean
    public SeedProvider seedProvider(Clock clock) {
        return new ClockSeedProvider(clock);
    }

    /**
     * Creates the immutable gem rule configuration from the existing application properties.
     *
     * @param probability configured probability of spawning a gem
     * @param maxGems maximum number of gems present at once
     * @return validated game configuration for the engine's gem spawner and start-game request
     */
    @Bean
    public GameConfig gameConfig(
            @Value("${labyrinth.gem.probability:0.15}") double probability,
            @Value("${labyrinth.gem.max-count:3}") int maxGems) {
        return new GameConfig(probability, maxGems);
    }

    /**
     * Exposes a supplier that creates a new mutable builder for each game creation.
     *
     * <p>The supplier itself is safe to share as a Spring singleton; the builder it returns is not.
     * Request-specific values must be applied to the newly returned instance.</p>
     *
     * @param clock the application clock used to timestamp the session
     * @param seedProvider resolves an omitted request seed
     * @param randomSourceFactory creates the session-owned seeded random stream
     * @return a factory for fresh {@link GameSessionBuilder} instances
     */
    @Bean
    public Supplier<GameSessionBuilder> sessionBuilderSupplier(
            Clock clock, SeedProvider seedProvider, RandomSourceFactory randomSourceFactory) {
        return () -> new GameSessionBuilder(clock, seedProvider, randomSourceFactory);
    }

}
