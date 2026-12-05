package com.alexu.cse223.labyrinth.observer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.events.GameDeleted;
import com.alexu.cse223.labyrinth.domain.events.GameEnded;
import com.alexu.cse223.labyrinth.domain.events.GameStarted;
import com.alexu.cse223.labyrinth.domain.events.GemCollected;
import com.alexu.cse223.labyrinth.domain.events.HeroMoved;
import com.alexu.cse223.labyrinth.domain.events.LifeLost;
import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.model.Score;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class HudProjectorTest {

    @Test
    void compassUsesLoopholeTeleportationWhenFindingTheRouteToAnExit() {
        var maze = TestMazes.of(
                "#########",
                "#S1####E#",
                "#######.#",
                "#1......#",
                "#########");
        var projector = new HudProjector(mazeId -> maze);

        projector.onEvent(new GameStarted(
                "g", 0, "Ada", maze.id(), "easy", 1L,
                new Position(1, 1), 3, maze.exits()));

        assertEquals("EAST", projector.find("g").orElseThrow().bearing());
    }

    @Test
    void projectsHudStateFromLifecycleAndTurnEvents() {
        var maze = TestMazes.of("#######", "#S#..E#", "#.....#", "#######");
        var projector = new HudProjector(mazeId -> maze);
        Position entrance = new Position(1, 1);
        Position lowerPassage = new Position(1, 2);

        projector.onEvent(new GameStarted("g", 0, "Ada", maze.id(), "easy", 1L, entrance, 3, maze.exits()));
        var started = projector.find("g").orElseThrow();
        assertEquals("SOUTH", started.bearing());
        assertEquals(3, started.lives());

        projector.onEvent(new HeroMoved("g", 1, entrance, lowerPassage));
        projector.onEvent(new GemCollected("g", 1, lowerPassage, 3, 1));
        var moved = projector.find("g").orElseThrow();
        assertEquals(lowerPassage, moved.position());
        assertEquals("EAST", moved.bearing());
        assertEquals(1, moved.gems());
        assertEquals(1, moved.turns());

        projector.onEvent(new LifeLost("g", 2, LifeLost.WELL, 2, entrance));
        var lifeLost = projector.find("g").orElseThrow();
        assertEquals(entrance, lifeLost.position());
        assertEquals(2, lifeLost.lives());
        assertEquals(2, lifeLost.turns());

        projector.onEvent(new GameEnded(
                "g", 3, GameStatus.WON, new Score(1, 3, 2, Duration.ofSeconds(5))));
        assertEquals("WON", projector.find("g").orElseThrow().status());

        projector.onEvent(new GameDeleted("g", 3));
        assertTrue(projector.find("g").isEmpty());
    }
}
