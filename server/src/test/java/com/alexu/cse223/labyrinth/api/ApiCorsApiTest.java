package com.alexu.cse223.labyrinth.api;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiCorsApiTest {

    private static final String ANGULAR = "http://localhost:4200";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void preflightFromTheAngularDevServerIsAllowed() throws Exception {
        mockMvc.perform(options("/api/games")
                        .header("Origin", ANGULAR)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", ANGULAR))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("POST")));
    }

    @Test
    void preflightForDeleteIsAllowed() throws Exception {
        mockMvc.perform(options("/api/games/some-id")
                        .header("Origin", ANGULAR)
                        .header("Access-Control-Request-Method", "DELETE"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", ANGULAR));
    }

    @Test
    void theLoopbackAddressOfTheDevServerIsAllowedToo() throws Exception {
        mockMvc.perform(get("/api/mazes").header("Origin", "http://127.0.0.1:4200"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:4200"));
    }

    @Test
    void anUnknownOriginIsRejected() throws Exception {
        mockMvc.perform(options("/api/games")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/mazes").header("Origin", "http://evil.example"))
                .andExpect(status().isForbidden());
    }

    @Test
    void theLocationHeaderOfACreatedGameIsReadableByTheBrowser() throws Exception {
        mockMvc.perform(post("/api/games")
                        .header("Origin", ANGULAR)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerName\":\"Ada\",\"mazeId\":\"maze-01\",\"level\":\"easy\",\"seed\":1}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Access-Control-Allow-Origin", ANGULAR))
                .andExpect(header().string("Access-Control-Expose-Headers", containsString("Location")));
    }

    @Test
    void requestsWithoutAnOriginHeaderAreNotAffected() throws Exception {
        mockMvc.perform(get("/api/levels")).andExpect(status().isOk());
    }
}
