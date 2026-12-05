package com.alexu.cse223.labyrinth.api;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class GameCreationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsAGameAndReturnsItsResourceLocation() throws Exception {
        mockMvc.perform(post("/api/games")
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
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.gameId").isNotEmpty())
                .andExpect(jsonPath("$.playerName").value("Ada"))
                .andExpect(jsonPath("$.maze.id").value("maze-01"))
                .andExpect(jsonPath("$.levelId").value("easy"))
                .andExpect(jsonPath("$.turn").value(0))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(header().string("Location", containsString("/api/games/")));
    }

    @Test
    void createsAGameWhenTheOptionalSeedIsOmitted() throws Exception {
        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "playerName": "Ada",
                                  "mazeId": "maze-01",
                                  "level": "easy"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId").isNotEmpty())
                .andExpect(jsonPath("$.maze.id").value("maze-01"));
    }

    @Test
    void rejectsAnUnknownMazeWithAStructuredNotFoundResponse() throws Exception {
        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "playerName": "Ada",
                                  "mazeId": "missing-maze",
                                  "level": "easy"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Maze 'missing-maze' was not found"));
    }

    @Test
    void rejectsAnUnknownLevelWithAStructuredNotFoundResponse() throws Exception {
        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "playerName": "Ada",
                                  "mazeId": "maze-01",
                                  "level": "missing-level"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Level 'missing-level' was not found"));
    }

    @Test
    void rejectsABlankPlayerNameWithAStructuredBadRequestResponse() throws Exception {
        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "playerName": " ",
                                  "mazeId": "maze-01",
                                  "level": "easy"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("playerName must not be blank"));
    }

    @Test
    void rejectsAMissingLevelWithThePublicFieldName() throws Exception {
        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "playerName": "Ada",
                                  "mazeId": "maze-01"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("level must not be blank"));
    }

    @Test
    void rejectsANullRequestBodyWithAStructuredBadRequestResponse() throws Exception {
        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("null"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));
    }
}
