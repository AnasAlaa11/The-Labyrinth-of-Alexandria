package com.alexu.cse223.labyrinth.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.alexu.cse223.labyrinth.domain.strategy.LevelDefinition;
import com.alexu.cse223.labyrinth.domain.strategy.LevelRegistry;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class LevelCatalogueApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LevelRegistry levelRegistry;

    @Test
    void listsEveryRegisteredLevelWithItsConfiguredMetadataInRegistryOrder() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/levels"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        List<LevelDefinition> registered = levelRegistry.all();
        assertEquals(registered.size(), response.size());

        for (int index = 0; index < registered.size(); index++) {
            LevelDefinition expected = registered.get(index);
            JsonNode actual = response.get(index);
            assertEquals(expected.id(), actual.get("id").asText());
            assertEquals(expected.displayName(), actual.get("name").asText());
            assertEquals(expected.enemyCount(), actual.get("enemyCount").asInt());
            assertFalse(actual.has("displayName"), "the public contract exposes the name property");
            assertEquals(3, actual.size(), "the level response must not expose internal fields");
        }

        assertEquals(registered.stream().map(LevelDefinition::id).sorted().toList(),
                registered.stream().map(LevelDefinition::id).toList(),
                "the registry catalogue must remain deterministic");
    }
}
