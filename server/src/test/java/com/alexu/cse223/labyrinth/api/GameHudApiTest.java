package com.alexu.cse223.labyrinth.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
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
class GameHudApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void returnsEventProjectedHudFieldsAndTheCurrentScoreForAGame() throws Exception {
        String id = createGameAndReadId();

        mockMvc.perform(get("/api/games/{id}/hud", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(id))
                .andExpect(jsonPath("$.playerName").value("Ada"))
                .andExpect(jsonPath("$.levelId").value("easy"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.lives").value(3))
                .andExpect(jsonPath("$.position.x").isNumber())
                .andExpect(jsonPath("$.position.y").isNumber())
                .andExpect(jsonPath("$.bearing").isNotEmpty())
                .andExpect(jsonPath("$.gems").value(0))
                .andExpect(jsonPath("$.turns").value(0))
                .andExpect(jsonPath("$.score.gemsCollected").value(0))
                .andExpect(jsonPath("$.score.turns").value(0))
                .andExpect(jsonPath("$.score.livesRemaining").value(3))
                .andExpect(jsonPath("$.score.elapsedSeconds").isNumber());
    }

    @Test
    void returnsStructuredNotFoundWhenTheGameDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/games/{id}/hud", "missing-game"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Game 'missing-game' was not found"));
    }

    @Test
    void updatesHudFromMoveEventsAndAgreesWithTheAuthoritativeMoveState() throws Exception {
        String id = createGameAndReadId();
        MvcResult moveResult = mockMvc.perform(post("/api/games/{id}/moves", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direction":"RIGHT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.gameId").value(id))
                .andExpect(jsonPath("$.state.turn").value(1))
                .andExpect(jsonPath("$.events", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.events[0].type").value("HeroMoved"))
                .andReturn();

        JsonNode moveResponse = objectMapper.readTree(moveResult.getResponse().getContentAsString());
        JsonNode state = moveResponse.get("state");
        MvcResult hudResult = mockMvc.perform(get("/api/games/{id}/hud", id))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode hud = objectMapper.readTree(hudResult.getResponse().getContentAsString());

        assertEquals(state.get("levelId").asText(), hud.get("levelId").asText());
        assertEquals(state.get("turn").asInt(), hud.get("turns").asInt());
        assertEquals(state.get("hero").get("x").asInt(), hud.get("position").get("x").asInt());
        assertEquals(state.get("hero").get("y").asInt(), hud.get("position").get("y").asInt());
        assertEquals(state.get("hero").get("lives").asInt(), hud.get("lives").asInt());
        assertEquals(state.get("hero").get("gemsCollected").asInt(), hud.get("gems").asInt());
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
