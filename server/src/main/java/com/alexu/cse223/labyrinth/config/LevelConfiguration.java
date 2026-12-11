package com.alexu.cse223.labyrinth.config;

import com.alexu.cse223.labyrinth.domain.strategy.EasyLevel;
import com.alexu.cse223.labyrinth.domain.strategy.HardLevel;
import com.alexu.cse223.labyrinth.domain.strategy.LevelDefinition;
import com.alexu.cse223.labyrinth.domain.strategy.LevelRegistry;
import com.alexu.cse223.labyrinth.domain.strategy.MediumLevel;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition-root registration for the selectable level providers.
 *
 * <p>Domain level definitions remain plain Java objects. A new level can be added by supplying another
 * {@link LevelDefinition} bean (for example from an application module's {@code @Configuration}); neither
 * this registry nor any existing level or movement strategy has to be edited.</p>
 */
@Configuration(proxyBeanMethods = false)
public class LevelConfiguration {

    /**
     * Registers Easy difficulty with its configured enemy count.
     * @param enemyCount value from {@code labyrinth.level.easy.enemy-count}, defaulting to two
     * @return Easy level definition using random-walk movement
     */
    @Bean
    public EasyLevel easyLevel(
            @Value("${labyrinth.level.easy.enemy-count:2}") int enemyCount) {
        return new EasyLevel(enemyCount);
    }

    /**
     * Registers Medium difficulty with its enemy count and sensing radius.
     * @param enemyCount value from {@code labyrinth.level.medium.enemy-count}, defaulting to three
     * @param sensingRadius value from {@code labyrinth.strategy.medium.sensing-radius}, defaulting to five
     * @return Medium level definition using radius-limited greedy movement
     */
    @Bean
    public MediumLevel mediumLevel(
            @Value("${labyrinth.level.medium.enemy-count:3}") int enemyCount,
            @Value("${labyrinth.strategy.medium.sensing-radius:5}") int sensingRadius) {
        return new MediumLevel(enemyCount, sensingRadius);
    }

    /**
     * Registers Hard difficulty with its configured enemy count.
     * @param enemyCount value from {@code labyrinth.level.hard.enemy-count}, defaulting to four
     * @return Hard level definition using shortest-path movement
     */
    @Bean
    public HardLevel hardLevel(
            @Value("${labyrinth.level.hard.enemy-count:4}") int enemyCount) {
        return new HardLevel(enemyCount);
    }

    /**
     * Builds a registry from every level definition supplied by dependency injection.
     * @param levelDefinitions all registered level beans
     * @return registry that validates identifiers and exposes available levels
     */
    @Bean
    public LevelRegistry levelRegistry(List<LevelDefinition> levelDefinitions) {
        return new LevelRegistry(levelDefinitions);
    }
}
