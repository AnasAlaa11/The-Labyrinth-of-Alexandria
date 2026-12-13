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
    void listsTenShippedMazesAsOrderedMetadata() throws Exception {
        mockMvc.perform(get("/api/mazes"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0].id").value("maze-01"))
                .andExpect(jsonPath("$[0].name").value("The Great Library"))
                .andExpect(jsonPath("$[0].width").value(15))
                .andExpect(jsonPath("$[0].height").value(11))
                .andExpect(jsonPath("$[0].grid").doesNotExist())
                .andExpect(jsonPath("$[1].id").value("maze-02"))
                .andExpect(jsonPath("$[1].name").value("The Scribes' Cell"))
                .andExpect(jsonPath("$[1].width").value(13))
                .andExpect(jsonPath("$[1].height").value(13))
                .andExpect(jsonPath("$[1].grid").doesNotExist())
                .andExpect(jsonPath("$[2].id").value("maze-03"))
                .andExpect(jsonPath("$[2].name").value("The Spiral Stair of Pharos"))
                .andExpect(jsonPath("$[2].width").value(19))
                .andExpect(jsonPath("$[2].height").value(15))
                .andExpect(jsonPath("$[2].grid").doesNotExist())
                .andExpect(jsonPath("$[3].id").value("maze-04"))
                .andExpect(jsonPath("$[3].name").value("The Hall of the Muses"))
                .andExpect(jsonPath("$[3].width").value(21))
                .andExpect(jsonPath("$[3].height").value(17))
                .andExpect(jsonPath("$[3].grid").doesNotExist())
                .andExpect(jsonPath("$[4].id").value("maze-05"))
                .andExpect(jsonPath("$[4].name").value("The Twin Courtyards"))
                .andExpect(jsonPath("$[4].width").value(25))
                .andExpect(jsonPath("$[4].height").value(19))
                .andExpect(jsonPath("$[4].grid").doesNotExist())
                .andExpect(jsonPath("$[5].id").value("maze-06"))
                .andExpect(jsonPath("$[5].name").value("The Archive of Papyri"))
                .andExpect(jsonPath("$[5].width").value(29))
                .andExpect(jsonPath("$[5].height").value(21))
                .andExpect(jsonPath("$[5].grid").doesNotExist())
                .andExpect(jsonPath("$[6].id").value("maze-07"))
                .andExpect(jsonPath("$[6].name").value("The Serpent Gallery"))
                .andExpect(jsonPath("$[6].width").value(21))
                .andExpect(jsonPath("$[6].height").value(37))
                .andExpect(jsonPath("$[6].grid").doesNotExist())
                .andExpect(jsonPath("$[7].id").value("maze-08"))
                .andExpect(jsonPath("$[7].name").value("The Four Wings of the Mouseion"))
                .andExpect(jsonPath("$[7].width").value(33))
                .andExpect(jsonPath("$[7].height").value(25))
                .andExpect(jsonPath("$[7].grid").doesNotExist())
                .andExpect(jsonPath("$[8].id").value("maze-09"))
                .andExpect(jsonPath("$[8].name").value("The Pharos Chambers"))
                .andExpect(jsonPath("$[8].width").value(37))
                .andExpect(jsonPath("$[8].height").value(29))
                .andExpect(jsonPath("$[8].grid").doesNotExist())
                .andExpect(jsonPath("$[9].id").value("maze-10"))
                .andExpect(jsonPath("$[9].name").value("The Heart of the Labyrinth"))
                .andExpect(jsonPath("$[9].width").value(39))
                .andExpect(jsonPath("$[9].height").value(39))
                .andExpect(jsonPath("$[9].grid").doesNotExist());
    }
}
