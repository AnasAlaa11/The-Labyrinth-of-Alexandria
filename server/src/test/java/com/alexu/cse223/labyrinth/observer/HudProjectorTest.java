package com.alexu.cse223.labyrinth.observer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.events.GameDeleted;
import com.alexu.cse223.labyrinth.domain.events.GameEnded;
import com.alexu.cse223.labyrinth.domain.events.GameStarted;
import com.alexu.cse223.labyrinth.domain.events.GemCollected;
import com.alexu.cse223.labyrinth.domain.events.GemSpawned;
import com.alexu.cse223.labyrinth.domain.events.HeroMoved;
import com.alexu.cse223.labyrinth.domain.events.LifeLost;
import com.alexu.cse223.labyrinth.domain.events.TeleportedThroughLoophole;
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
        assertEquals("easy", started.levelId());
        assertEquals("SOUTH", started.bearing());
        assertEquals(3, started.lives());

        projector.onEvent(new HeroMoved("g", 1, entrance, lowerPassage));
        var heroMoved = projector.find("g").orElseThrow();
        assertEquals("easy", heroMoved.levelId());
        assertEquals(lowerPassage, heroMoved.position());
        assertEquals("EAST", heroMoved.bearing());
        assertEquals(1, heroMoved.turns());

        projector.onEvent(new GemSpawned("g", 1, new Position(3, 2)));
        assertEquals(heroMoved, projector.find("g").orElseThrow(),
                "a spawned gem belongs to the board projection, not HUD counters");

        Position teleportedPosition = new Position(2, 2);
        projector.onEvent(new TeleportedThroughLoophole("g", 2, lowerPassage, teleportedPosition));
        var teleported = projector.find("g").orElseThrow();
        assertEquals("easy", teleported.levelId());
        assertEquals(teleportedPosition, teleported.position());
        assertEquals(2, teleported.turns());

        projector.onEvent(new GemCollected("g", 2, teleportedPosition, 3, 1));
        var gemCollected = projector.find("g").orElseThrow();
        assertEquals("easy", gemCollected.levelId());
        assertEquals(teleportedPosition, gemCollected.position());
        assertEquals(1, gemCollected.gems());
        assertEquals(2, gemCollected.turns());

        projector.onEvent(new LifeLost("g", 3, LifeLost.WELL, 2, entrance));
        var lifeLost = projector.find("g").orElseThrow();
        assertEquals("easy", lifeLost.levelId());
        assertEquals(entrance, lifeLost.position());
        assertEquals(2, lifeLost.lives());
        assertEquals(3, lifeLost.turns());

        projector.onEvent(new GameEnded(
                "g", 4, GameStatus.WON, new Score(1, 4, 2, Duration.ofSeconds(5))));
        var ended = projector.find("g").orElseThrow();
        assertEquals("easy", ended.levelId());
        assertEquals("WON", ended.status());

        projector.onEvent(new GameDeleted("g", 3));
        assertTrue(projector.find("g").isEmpty());
    }
}
