package com.alexu.cse223.labyrinth.domain.strategy;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** Verifies property-driven level wiring and open registration through an ordinary provider bean. */
@SpringBootTest(properties = {
        "labyrinth.level.easy.enemy-count=5",
        "labyrinth.level.medium.enemy-count=6",
        "labyrinth.level.hard.enemy-count=7",
        "labyrinth.strategy.medium.sensing-radius=1"
})
@AutoConfigureMockMvc
@Import(LevelRegistryConfigurationTest.FourthLevelRegistration.class)
class LevelRegistryConfigurationTest {

    @Autowired
    private LevelRegistry registry;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void configurationRegistersProductionLevelsAndAnAdditionalProvider() {
        assertEquals(4, registry.all().size());
        assertEquals(5, registry.find("easy").orElseThrow().enemyCount());
        assertEquals(6, registry.find("medium").orElseThrow().enemyCount());
        assertEquals(7, registry.find("hard").orElseThrow().enemyCount());
        assertTrue(registry.find("nightmare").isPresent());
    }

    @Test
    void additionalProviderAppearsInTheExistingLevelsEndpoint() throws Exception {
        mockMvc.perform(get("/api/levels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[3].id").value("nightmare"))
                .andExpect(jsonPath("$[3].name").value("Nightmare (test fixture)"))
                .andExpect(jsonPath("$[3].enemyCount").value(2));
    }

    @Test
    void mediumStrategyReceivesItsConfiguredRadiusThroughCompositionWiring() {
        var strategy = registry.find("medium").orElseThrow().createStrategy();
        assertInstanceOf(GreedyChaseStrategy.class, strategy);

        ScriptedRandom random = new ScriptedRandom().ints(0);
        MovementContext context = new MovementContext(
                new Position(3, 3),
                new Position(5, 3),
                TestMazes.of(
                        "########",
                        "#S.....#",
                        "#......#",
                        "#......#",
                        "#......#",
                        "#......#",
                        "#.....E#",
                        "########"),
                java.util.Set.of(),
                random);

        // Distance is two: radius=1 means random-walk fallback (UP is the first legal move).
        assertEquals(new Position(3, 2), strategy.nextPosition(context));
        assertEquals(1, random.draws);
    }

    /** This provider is in test configuration, not component-scanned from the domain package. */
    @TestConfiguration(proxyBeanMethods = false)
    static class FourthLevelRegistration {

        @Bean
        LevelDefinition nightmareLevel() {
            return new FourthLevelFixture();
        }
    }
}
