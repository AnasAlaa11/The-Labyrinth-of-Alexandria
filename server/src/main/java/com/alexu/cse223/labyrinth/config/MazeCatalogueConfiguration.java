package com.alexu.cse223.labyrinth.config;

import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import com.alexu.cse223.labyrinth.domain.creation.MazeValidator;
import com.alexu.cse223.labyrinth.facade.GameFacade;
import com.alexu.cse223.labyrinth.infrastructure.JsonMazeAdapter;
import com.alexu.cse223.labyrinth.infrastructure.LegacyTextMazeAdapter;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MazeCatalogueConfiguration {

    @Bean
    public MazeCatalogue mazeCatalogue() {
        return new MazeCatalogue(
                List.of(
                        new JsonMazeAdapter("mazes/maze-01.json"),
                        new LegacyTextMazeAdapter("mazes/maze-02.txt")),
                new MazeValidator());
    }

    @Bean
    public GameFacade gameFacade(MazeCatalogue mazeCatalogue) {
        return new GameFacade(mazeCatalogue);
    }
}
