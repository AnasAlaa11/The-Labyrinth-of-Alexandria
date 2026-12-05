package com.alexu.cse223.labyrinth.api;

import com.alexu.cse223.labyrinth.api.dto.MazeSummaryResponse;
import com.alexu.cse223.labyrinth.facade.GameFacade;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/mazes")
public class MazeController {

    private final GameFacade gameFacade;

    public MazeController(GameFacade gameFacade) {
        this.gameFacade = gameFacade;
    }

    @GetMapping
    public List<MazeSummaryResponse> listMazes() {
        return gameFacade.listMazes().stream()
                .map(maze -> new MazeSummaryResponse(maze.id(), maze.name(), maze.width(), maze.height()))
                .toList();
    }
}
