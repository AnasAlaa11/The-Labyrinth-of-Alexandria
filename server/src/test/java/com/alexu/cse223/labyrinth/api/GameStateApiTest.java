package com.alexu.cse223.labyrinth.api;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class GameStateApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void retrievesTheInitialStateOfACreatedGame() throws Exception {
        String id = createGameAndReadId();

        mockMvc.perform(get("/api/games/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.gameId").value(id))
                .andExpect(jsonPath("$.playerName").value("Ada"))
                .andExpect(jsonPath("$.maze.id").value("maze-01"))
                .andExpect(jsonPath("$.levelId").value("easy"))
                .andExpect(jsonPath("$.seed").value(123))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.turn").value(0))
                .andExpect(jsonPath("$.hero.lives").value(3))
                .andExpect(jsonPath("$.hero.gemsCollected").value(0))
                .andExpect(jsonPath("$.enemies", hasSize(2)))
                .andExpect(jsonPath("$.gems", hasSize(0)))
                .andExpect(jsonPath("$.maze.tiles").isArray());
    }

    @Test
    void returnsStructuredNotFoundForAnUnknownGame() throws Exception {
        mockMvc.perform(get("/api/games/{id}", "missing-game"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Game 'missing-game' was not found"));
    }

    private String createGameAndReadId() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "playerName": "Ada",
                                  "mazeId": "maze-01",
                                  "level": "easy",
                                  "seed": 123
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("gameId").asText();
    }
}
