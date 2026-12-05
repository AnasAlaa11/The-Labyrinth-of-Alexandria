package com.alexu.cse223.labyrinth.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class GameRestartApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void restartResetsTheGameWhilePreservingItsIdentityAndSetup() throws Exception {
        String id = createGameAndReadId();
        mockMvc.perform(post("/api/games/{id}/moves", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direction":"RIGHT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.turn").value(1));

        mockMvc.perform(post("/api/games/{id}/restart", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(id))
                .andExpect(jsonPath("$.playerName").value("Ada"))
                .andExpect(jsonPath("$.maze.id").value("maze-01"))
                .andExpect(jsonPath("$.levelId").value("easy"))
                .andExpect(jsonPath("$.seed").value(123))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.turn").value(0))
                .andExpect(jsonPath("$.hero.lives").value(3))
                .andExpect(jsonPath("$.hero.gemsCollected").value(0));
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
