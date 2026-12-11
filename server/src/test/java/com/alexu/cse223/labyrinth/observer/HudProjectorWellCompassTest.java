package com.alexu.cse223.labyrinth.observer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alexu.cse223.labyrinth.domain.events.GameStarted;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.support.TestMazes;
import org.junit.jupiter.api.Test;

class HudProjectorWellCompassTest {

    @Test
    void theCompassNeverPointsTowardsAWellEvenWhenThatIsTheShortestRoute() {
        // The straight way east is shorter (4 steps) but crosses the well at (3,1).
        // The safe way goes down, along the bottom corridor and up again.
        var maze = TestMazes.of(
                "#######",
                "#S.W.E#",
                "#.###.#",
                "#.....#",
                "#######");
        var projector = new HudProjector(mazeId -> maze);

        projector.onEvent(new GameStarted(
                "g", 0, "Ada", maze.id(), "easy", 1L, new Position(1, 1), 3, maze.exits()));

        assertEquals("SOUTH", projector.find("g").orElseThrow().bearing());
    }

    @Test
    void theCompassStillPointsEastWhenThereIsNoWellOnTheDirectRoute() {
        var maze = TestMazes.of(
                "#######",
                "#S...E#",
                "#.###.#",
                "#.....#",
                "#######");
        var projector = new HudProjector(mazeId -> maze);

        projector.onEvent(new GameStarted(
                "g", 0, "Ada", maze.id(), "easy", 1L, new Position(1, 1), 3, maze.exits()));

        assertEquals("EAST", projector.find("g").orElseThrow().bearing());
    }
}
