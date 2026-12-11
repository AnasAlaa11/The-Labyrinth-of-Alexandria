package com.alexu.cse223.labyrinth.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.port.GameRepository;
import com.alexu.cse223.labyrinth.domain.strategy.LevelRegistry;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Every failure of the REST layer must come back as the same JSON error body with the right status code. */
@SpringBootTest
@AutoConfigureMockMvc
class ApiErrorHandlingApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private MazeCatalogue mazeCatalogue;

    @Autowired
    private LevelRegistry levelRegistry;

    @Autowired
    private GameConfig gameConfig;

    @Autowired
    private Supplier<GameSessionBuilder> sessionBuilderSupplier;

    @Test
    void malformedJsonIsABadRequestWithTheCommonBody() throws Exception {
        mockMvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON).content("{ not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("Request body is missing or malformed"));
    }

    @Test
    void aMissingOrNullBodyIsABadRequest() throws Exception {
        mockMvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        mockMvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON).content("null"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        mockMvc.perform(post("/api/games/any-id/moves").contentType(MediaType.APPLICATION_JSON).content("null"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void aMoveWithoutADirectionIsABadRequest() throws Exception {
        String id = createGame();
        mockMvc.perform(post("/api/games/{id}/moves", id).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));
    }

    @Test
    void everyGameEndpointAnswers404ForAnUnknownGame() throws Exception {
        mockMvc.perform(get("/api/games/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Game 'nope' was not found"));
        mockMvc.perform(get("/api/games/nope/hud")).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/games/nope/moves").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"direction\":\"UP\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/games/nope/restart")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/games/nope")).andExpect(status().isNotFound());
    }

    @Test
    void errorBodiesNameTheRequestPath() throws Exception {
        mockMvc.perform(get("/api/games/nope"))
                .andExpect(jsonPath("$.instance").value("/api/games/nope"));
    }

    @Test
    void anUnknownUrlIsA404WithTheCommonBody() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void aWrongHttpMethodIsA405WithTheCommonBody() throws Exception {
        mockMvc.perform(post("/api/mazes"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void aNonJsonBodyIsA415WithTheCommonBody() throws Exception {
        mockMvc.perform(post("/api/games").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void anUnexpectedFailureIsA500WithoutInternalDetails() throws Exception {
        // A game that was saved without ever publishing GameStarted has no HUD projection: a server-side
        // inconsistency, not a client mistake.
        GameSession orphan = sessionBuilderSupplier.get()
                .withId("orphan-without-hud")
                .withPlayerName("Ada")
                .withMaze(mazeCatalogue.find("maze-01").orElseThrow())
                .withLevel(levelRegistry.find("easy").orElseThrow())
                .withSeed(1L)
                .withConfig(gameConfig)
                .build();
        gameRepository.save(orphan);

        mockMvc.perform(get("/api/games/{id}/hud", orphan.id()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.title").value("Internal Server Error"))
                .andExpect(jsonPath("$.detail").value("Unexpected server error"))
                .andExpect(content().string(not(containsString("projection"))));
    }

    @Test
    void theLevelCanBeSentAsLevelIdToo() throws Exception {
        mockMvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerName\":\"Ada\",\"mazeId\":\"maze-01\",\"levelId\":\"medium\",\"seed\":7}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.levelId").value("medium"));
    }

    @Test
    void whenNoLevelIsSentTheErrorNamesTheLevelField() throws Exception {
        mockMvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerName\":\"Ada\",\"mazeId\":\"maze-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("level must not be blank"));
    }

    private String createGame() throws Exception {
        String body = mockMvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerName\":\"Ada\",\"mazeId\":\"maze-01\",\"level\":\"easy\",\"seed\":5}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return new com.fasterxml.jackson.databind.ObjectMapper().readTree(body).get("gameId").asText();
    }
}
