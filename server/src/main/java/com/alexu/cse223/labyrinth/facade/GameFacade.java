package com.alexu.cse223.labyrinth.facade;

import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import java.util.List;

public final class GameFacade {

    private final MazeCatalogue mazeCatalogue;

    public GameFacade(MazeCatalogue mazeCatalogue) {
        this.mazeCatalogue = mazeCatalogue;
    }

    public List<MazeSummary> listMazes() {
        return mazeCatalogue.all().stream()
                .map(maze -> new MazeSummary(maze.id(), maze.name(), maze.width(), maze.height()))
                .toList();
    }
}
