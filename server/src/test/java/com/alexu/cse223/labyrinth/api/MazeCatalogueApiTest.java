package com.alexu.cse223.labyrinth.api;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class MazeCatalogueApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsShippedMazesAsOrderedMetadata() throws Exception {
        mockMvc.perform(get("/api/mazes"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].id").value("maze-01"))
                .andExpect(jsonPath("$[0].name").value("The Great Library"))
                .andExpect(jsonPath("$[0].width").isNumber())
                .andExpect(jsonPath("$[0].height").isNumber())
                .andExpect(jsonPath("$[0].grid").doesNotExist())
                .andExpect(jsonPath("$[1].id").value("maze-02"))
                .andExpect(jsonPath("$[1].name").value("The Old Cistern"))
                .andExpect(jsonPath("$[2].id").value("maze-dfs"))
                .andExpect(jsonPath("$[2].name").value("The Forgotten Passage"))
                .andExpect(jsonPath("$[3].id").value("maze-prim"))
                .andExpect(jsonPath("$[4].id").value("maze-rooms"));
    }
}
