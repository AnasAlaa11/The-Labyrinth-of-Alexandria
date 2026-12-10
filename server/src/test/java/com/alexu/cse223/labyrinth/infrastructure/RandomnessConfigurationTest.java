package com.alexu.cse223.labyrinth.infrastructure;

import com.alexu.cse223.labyrinth.config.RandomnessConfiguration;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.port.RandomSourceFactory;
import com.alexu.cse223.labyrinth.domain.port.SeedProvider;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class RandomnessConfigurationTest {

    @Test
    void registersClockAndRandomnessAdapterBeans() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(RandomnessConfiguration.class)) {
            assertNotNull(context.getBean(Clock.class));
            assertInstanceOf(SeededRandomSourceFactory.class, context.getBean(RandomSourceFactory.class));
            assertInstanceOf(ClockSeedProvider.class, context.getBean(SeedProvider.class));
            assertEquals(GameConfig.DEFAULT, context.getBean(GameConfig.class));
        }
    }
}
