package com.alexu.cse223.labyrinth.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.support.Fixture;
import com.alexu.cse223.labyrinth.support.FixedStrategy;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class HeroAndSessionTest {

    private final Maze maze = TestMazes.of(
            "#######",
            "#S..W.#",
            "#.....#",
            "#....E#",
            "#######");

    private GameSession session(List<Enemy> enemies) {
        return new GameSession("g", new GameSetup("p", "m", "easy", 1L), maze, enemies,
                new ScriptedRandom(), Fixture.T0);
    }

    @Test
    void heroStartsWithThreeLivesAndNoGems() {
        Hero h = new Hero(new Position(1, 1));
        assertEquals(3, h.lives());
        assertEquals(0, h.gemsCollected());
        assertTrue(h.isAlive());
    }

    @Test
    void livesNeverGoBelowZero() {
        Hero h = new Hero(new Position(1, 1));
        h.loseLife();
        h.loseLife();
        assertEquals(0, h.loseLife());
        assertEquals(0, h.loseLife());
        assertFalse(h.isAlive());
    }

    @Test
    void gemGivesALifeUpToTheCapButAlwaysCounts() {
        Hero h = new Hero(new Position(1, 1));
        assertTrue(h.collectGem());
        assertTrue(h.collectGem());
        assertEquals(5, h.lives());
        assertFalse(h.collectGem());
        assertEquals(5, h.lives());
        assertEquals(3, h.gemsCollected());
    }

    @Test
    void newSessionStartsOnTheEntranceInProgress() {
        GameSession s = session(List.of());
        assertEquals(new Position(1, 1), s.hero().position());
        assertEquals(GameStatus.IN_PROGRESS, s.status());
        assertEquals(0, s.turn());
        assertFalse(s.isFinished());
        assertTrue(s.endedAt().isEmpty());
    }

    @Test
    void enemiesCannotStartOnForbiddenCellsOrShareACell() {
        assertThrows(IllegalArgumentException.class,
                () -> session(List.of(new Enemy(1, new Position(4, 1), new FixedStrategy()))));
        assertThrows(IllegalArgumentException.class,
                () -> session(List.of(new Enemy(1, new Position(1, 1), new FixedStrategy()))));
        assertThrows(IllegalArgumentException.class,
                () -> session(List.of(new Enemy(1, new Position(9, 9), new FixedStrategy()))));
        assertThrows(IllegalArgumentException.class, () -> session(List.of(
                new Enemy(1, new Position(3, 2), new FixedStrategy()),
                new Enemy(2, new Position(3, 2), new FixedStrategy()))));
    }

    @Test
    void freeFloorCellsExcludeHeroEnemyGemAndNonFloor() {
        GameSession s = session(List.of(new Enemy(1, new Position(2, 1), new FixedStrategy())));
        s.addGem(new Gem(new Position(3, 1)));
        List<Position> free = s.freeFloorCells();
        assertFalse(free.contains(new Position(1, 1)));
        assertFalse(free.contains(new Position(2, 1)));
        assertFalse(free.contains(new Position(3, 1)));
        assertFalse(free.contains(new Position(4, 1)));
        assertFalse(free.contains(new Position(5, 3)));
        assertEquals(new Position(5, 1), free.get(0));
    }

    @Test
    void gemsCanBeAddedFoundAndRemoved() {
        GameSession s = session(List.of());
        Position p = new Position(2, 2);
        assertTrue(s.gemAt(p).isEmpty());
        s.addGem(new Gem(p));
        assertTrue(s.gemAt(p).isPresent());
        assertEquals(1, s.gems().size());
        s.removeGemAt(p);
        assertTrue(s.gems().isEmpty());
    }

    @Test
    void firstResultWinsAndEndTimeIsStampedOnce() {
        GameSession s = session(List.of());
        s.markEnded(Fixture.T0.plusSeconds(5));
        assertTrue(s.endedAt().isEmpty());
        s.finish(GameStatus.WON);
        s.finish(GameStatus.LOST);
        assertEquals(GameStatus.WON, s.status());
        s.markEnded(Fixture.T0.plusSeconds(30));
        s.markEnded(Fixture.T0.plusSeconds(60));
        assertEquals(Fixture.T0.plusSeconds(30), s.endedAt().orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> session(List.of()).finish(GameStatus.IN_PROGRESS));
    }

    @Test
    void scoreUsesNowWhileRunningAndEndTimeAfterwards() {
        GameSession s = session(List.of());
        assertEquals(Duration.ofSeconds(10), s.score(Fixture.T0.plusSeconds(10)).elapsed());
        s.finish(GameStatus.LOST);
        s.markEnded(Fixture.T0.plusSeconds(20));
        assertEquals(Duration.ofSeconds(20), s.score(Fixture.T0.plusSeconds(99)).elapsed());
    }

    @Test
    void movementContextListsOnlyFreeFloorNeighbours() {
        Position self = new Position(3, 2);
        MovementContext ctx = new MovementContext(self, new Position(1, 1), maze,
                java.util.Set.of(new Position(3, 3)), new ScriptedRandom());
        assertEquals(List.of(new Position(3, 1), new Position(2, 2), new Position(4, 2)), ctx.legalMoves());
    }

    @Test
    void gameConfigValidatesItsParameters() {
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(1.5, 3));
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(-0.1, 3));
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(0.5, -1));
        assertEquals(0.15, GameConfig.DEFAULT.gemProbability(), 1e-9);
    }
}
