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

    @Bean
    public EasyLevel easyLevel(
            @Value("${labyrinth.level.easy.enemy-count:2}") int enemyCount) {
        return new EasyLevel(enemyCount);
    }

    @Bean
    public MediumLevel mediumLevel(
            @Value("${labyrinth.level.medium.enemy-count:3}") int enemyCount,
            @Value("${labyrinth.strategy.medium.sensing-radius:5}") int sensingRadius) {
        return new MediumLevel(enemyCount, sensingRadius);
    }

    @Bean
    public HardLevel hardLevel(
            @Value("${labyrinth.level.hard.enemy-count:4}") int enemyCount) {
        return new HardLevel(enemyCount);
    }

    @Bean
    public LevelRegistry levelRegistry(List<LevelDefinition> levelDefinitions) {
        return new LevelRegistry(levelDefinitions);
    }
}
