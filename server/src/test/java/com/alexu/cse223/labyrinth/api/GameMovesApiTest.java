package com.alexu.cse223.labyrinth.api;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import com.alexu.cse223.labyrinth.domain.port.GameRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class GameMovesApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameRepository gameRepository;

    @Test
    void aValidMoveAdvancesTheGameAndReturnsItsUpdatedState() throws Exception {
        String id = createGameAndReadId();

        mockMvc.perform(post("/api/games/{id}/moves", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direction":"RIGHT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state.gameId").value(id))
                .andExpect(jsonPath("$.state.turn").value(1))
                .andExpect(jsonPath("$.state.hero.x").value(2))
                .andExpect(jsonPath("$.state.hero.y").value(1))
                .andExpect(jsonPath("$.events", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.events[0].type").value("HeroMoved"))
                .andExpect(jsonPath("$.events[0].turn").value(1))
                .andExpect(jsonPath("$.events[0].data.from.x").value(1))
                .andExpect(jsonPath("$.events[0].data.to.x").value(2));
    }

    @Test
    void walkingIntoAWallReturnsBadRequestAndDoesNotAdvanceTheGame() throws Exception {
        String id = createGameAndReadId();

        mockMvc.perform(post("/api/games/{id}/moves", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direction":"UP"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value(containsString("wall")));

        mockMvc.perform(get("/api/games/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(id))
                .andExpect(jsonPath("$.turn").value(0));
    }

    @Test
    void anUnknownDirectionReturnsBadRequestAndDoesNotAdvanceTheGame() throws Exception {
        String id = createGameAndReadId();

        mockMvc.perform(post("/api/games/{id}/moves", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direction":"NORTH"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));

        mockMvc.perform(get("/api/games/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(id))
                .andExpect(jsonPath("$.turn").value(0));
    }

    @Test
    void aFinishedGameCannotBeMovedAgain() throws Exception {
        String id = createGameAndReadId();
        GameSession session = gameRepository.findById(id).orElseThrow();
        session.finish(GameStatus.WON, Instant.now());

        mockMvc.perform(post("/api/games/{id}/moves", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direction":"RIGHT"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflict"));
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
