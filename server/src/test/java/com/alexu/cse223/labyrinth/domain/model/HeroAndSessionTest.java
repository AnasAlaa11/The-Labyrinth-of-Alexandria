package com.alexu.cse223.labyrinth.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.support.Fixture;
import com.alexu.cse223.labyrinth.support.FixedStrategy;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
    void movingAndReturningOnlyChangeTheHeroPosition() {
        Hero h = new Hero(new Position(1, 1));
        h.collectGem();
        int livesBeforeMove = h.lives();
        int gemsBeforeMove = h.gemsCollected();

        h.moveTo(new Position(2, 1));
        assertEquals(new Position(2, 1), h.position());
        h.returnTo(new Position(1, 1));
        assertEquals(new Position(1, 1), h.position());
        assertEquals(livesBeforeMove, h.lives());
        assertEquals(gemsBeforeMove, h.gemsCollected());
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
        assertEquals(GameConfig.DEFAULT, s.config());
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
    void enemyMayOccupyAnExitButCannotStartOnTheHeroEntrance() {
        GameSession withEnemyOnExit = session(List.of(
                new Enemy(1, new Position(5, 3), new FixedStrategy())));
        assertEquals(new Position(5, 3), withEnemyOnExit.enemies().get(0).position());
        assertThrows(IllegalArgumentException.class, () -> session(List.of(
                new Enemy(1, new Position(1, 1), new FixedStrategy()))));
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
        assertEquals(List.of(
                new Position(5, 1),
                new Position(1, 2), new Position(2, 2), new Position(3, 2),
                new Position(4, 2), new Position(5, 2),
                new Position(1, 3), new Position(2, 3), new Position(3, 3), new Position(4, 3)
        ), free);
        assertEquals(free, s.freeFloorCells(), "free-cell iteration order must remain stable");
    }

    @Test
    void aggregateCollectionsCannotBeMutatedThroughAccessors() {
        GameSession s = session(List.of(new Enemy(1, new Position(2, 1), new FixedStrategy())));
        assertThrows(UnsupportedOperationException.class, () -> s.enemies().clear());

        List<Gem> beforeAddition = s.gems();
        s.addGem(new Gem(new Position(3, 1)));
        assertTrue(beforeAddition.isEmpty(), "the previously returned gem list is a snapshot");
        assertThrows(UnsupportedOperationException.class, () -> s.gems().clear());
        assertEquals(1, s.gems().size());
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
                Set.of(new Position(3, 3)), new ScriptedRandom());
        assertEquals(List.of(new Position(3, 1), new Position(2, 2), new Position(4, 2)), ctx.legalMoves());
    }

    @Test
    void enemyDelegatesToItsCurrentStrategyAndSupportsReplacement() {
        MovementContext context = new MovementContext(new Position(2, 2), new Position(1, 1), maze,
                Set.of(), new ScriptedRandom());
        FixedStrategy first = new FixedStrategy(new Position(3, 2));
        FixedStrategy second = new FixedStrategy(new Position(2, 3));
        Enemy enemy = new Enemy(7, new Position(2, 2), first);

        assertEquals(new Position(3, 2), enemy.chooseNext(context));
        assertEquals(1, first.calls);
        enemy.changeStrategy(second);
        assertEquals(new Position(2, 3), enemy.chooseNext(context));
        assertEquals(1, second.calls);
    }

    @Test
    void contextForContainsOnlyOtherSessionEnemiesAndUsesSessionRandomSource() {
        ScriptedRandom random = new ScriptedRandom();
        Enemy first = new Enemy(1, new Position(2, 1), new FixedStrategy());
        Enemy second = new Enemy(2, new Position(4, 2), new FixedStrategy());
        GameSession s = new GameSession("ctx", new GameSetup("p", "m", "easy", 3L), maze,
                List.of(first, second), random, Fixture.T0);

        MovementContext context = s.contextFor(first);
        assertEquals(first.position(), context.self());
        assertEquals(s.hero().position(), context.hero());
        assertSame(maze, context.maze());
        assertEquals(Set.of(second.position()), context.occupied());
        assertFalse(context.occupied().contains(first.position()));
        assertSame(random, context.random());
        assertThrows(IllegalArgumentException.class,
                () -> s.contextFor(new Enemy(3, new Position(3, 2), new FixedStrategy())));
        second.moveTo(first.position());
        assertThrows(IllegalStateException.class, () -> s.contextFor(first),
                "a mutated session must not hide an enemy overlapping the current enemy");
    }

    @Test
    void movementContextDefensivelyCopiesOccupancyAndPreservesNeighborOrder() {
        Position self = new Position(3, 2);
        Position blocked = new Position(3, 3);
        Set<Position> supplied = new HashSet<>(Set.of(self, blocked));
        MovementContext context = new MovementContext(self, new Position(1, 1), maze, supplied,
                new ScriptedRandom());
        supplied.clear();

        assertEquals(Set.of(blocked), context.occupied());
        assertThrows(UnsupportedOperationException.class, () -> context.occupied().clear());
        assertEquals(List.of(new Position(3, 1), new Position(2, 2), new Position(4, 2)),
                context.legalMoves());
    }

    @Test
    void movementContextAllowsEntranceAndExitButStillRejectsForbiddenTiles() {
        MovementContext nearEntrance = new MovementContext(
                new Position(2, 1), new Position(1, 2), maze, Set.of(), new ScriptedRandom());
        assertTrue(nearEntrance.legalMoves().contains(new Position(1, 1)));

        MovementContext nearExit = new MovementContext(
                new Position(4, 3), new Position(3, 3), maze, Set.of(), new ScriptedRandom());
        assertTrue(nearExit.legalMoves().contains(new Position(5, 3)));

        MovementContext nearWell = new MovementContext(
                new Position(3, 1), new Position(1, 2), maze, Set.of(), new ScriptedRandom());
        assertFalse(nearWell.legalMoves().contains(new Position(4, 1)));
    }

    @Test
    void addingGemsRejectsDuplicatesAndNonFloorOrOutOfBoundsCells() {
        GameSession s = session(List.of(new Enemy(1, new Position(2, 1), new FixedStrategy())));
        Position floor = new Position(3, 1);
        s.addGem(new Gem(floor));
        assertThrows(IllegalArgumentException.class, () -> s.addGem(new Gem(floor)));
        assertThrows(IllegalArgumentException.class, () -> s.addGem(new Gem(new Position(1, 1))));
        assertThrows(IllegalArgumentException.class, () -> s.addGem(new Gem(new Position(0, 0))));
        assertThrows(IllegalArgumentException.class, () -> s.addGem(new Gem(new Position(-1, 1))));

        // Existing Engine tests intentionally prepare a gem under an enemy to verify collision precedence.
        Position enemyCell = new Position(2, 1);
        s.addGem(new Gem(enemyCell));
        assertTrue(s.gemAt(enemyCell).isPresent());
        assertEquals(2, s.gems().size());
    }

    @Test
    void finalScoreUsesRecordedEndTimeWithoutReadingTheClock() {
        GameSession s = session(List.of());
        assertThrows(IllegalStateException.class, s::score);
        s.finish(GameStatus.WON);
        assertThrows(IllegalStateException.class, s::score,
                "a terminal status without a recorded end time is not enough for a final score");
        s.markEnded(Fixture.T0.plusSeconds(25));
        assertEquals(Duration.ofSeconds(25), s.score().elapsed());

        GameSession timestamped = session(List.of());
        timestamped.finish(GameStatus.LOST, Fixture.T0.plusSeconds(30));
        assertEquals(Duration.ofSeconds(30), timestamped.score().elapsed());
        timestamped.finish(GameStatus.WON, Fixture.T0.plusSeconds(60));
        assertEquals(GameStatus.LOST, timestamped.status());
        assertEquals(Duration.ofSeconds(30), timestamped.score().elapsed());
        assertThrows(IllegalStateException.class, timestamped::incrementTurn);
    }

    @Test
    void gameConfigValidatesItsParameters() {
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(1.5, 3));
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(-0.1, 3));
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(Double.NaN, 3));
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(Double.POSITIVE_INFINITY, 3));
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(0.5, -1));
        assertEquals(0.15, GameConfig.DEFAULT.gemProbability(), 1e-9);
    }

    @Test
    void domainModelRejectsNullRequiredReferences() {
        Hero hero = new Hero(new Position(1, 1));
        Enemy enemy = new Enemy(1, new Position(2, 1), new FixedStrategy());
        assertThrows(NullPointerException.class, () -> new Hero(null));
        assertThrows(NullPointerException.class, () -> hero.moveTo(null));
        assertThrows(NullPointerException.class, () -> hero.returnTo(null));
        assertThrows(NullPointerException.class, () -> new Enemy(2, null, new FixedStrategy()));
        assertThrows(NullPointerException.class, () -> new Enemy(2, new Position(2, 1), null));
        assertThrows(NullPointerException.class, () -> enemy.moveTo(null));
        assertThrows(NullPointerException.class, () -> enemy.changeStrategy(null));
        assertThrows(NullPointerException.class, () -> new Gem(null));
        assertThrows(NullPointerException.class, () -> new GameSetup(null, "maze", "easy", 1L));
    }

    @Test
    void gameSetupKeepsIdentifiersAndTheResolvedSeed() {
        GameSetup setup = new GameSetup("player", "maze-2", "hard", 987654321L);
        assertEquals("player", setup.playerName());
        assertEquals("maze-2", setup.mazeId());
        assertEquals("hard", setup.levelId());
        assertEquals(987654321L, setup.seed());
        assertThrows(IllegalArgumentException.class, () -> new GameSetup(" ", "maze", "easy", 1L));
    }
}
