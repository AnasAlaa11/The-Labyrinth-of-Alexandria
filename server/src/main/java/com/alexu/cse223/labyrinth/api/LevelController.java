package com.alexu.cse223.labyrinth.api;

import com.alexu.cse223.labyrinth.api.dto.LevelSummaryResponse;
import com.alexu.cse223.labyrinth.facade.GameFacade;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST boundary for the levels available to a new game. */
@RestController
@RequestMapping("/api/levels")
public class LevelController {

    private final GameFacade gameFacade;

    /**
     * Creates the level resource controller.
     *
     * @param gameFacade application facade that provides registered level summaries
     */
    public LevelController(GameFacade gameFacade) {
        this.gameFacade = gameFacade;
    }

    /**
     * Lists all registered levels without embedding catalogue or domain logic in the REST layer.
     *
     * @return registered levels with their public name and configured enemy count
     */
    @GetMapping
    public List<LevelSummaryResponse> listLevels() {
        return gameFacade.listLevels().stream()
                .map(level -> new LevelSummaryResponse(level.id(), level.displayName(), level.enemyCount()))
                .toList();
    }
}
