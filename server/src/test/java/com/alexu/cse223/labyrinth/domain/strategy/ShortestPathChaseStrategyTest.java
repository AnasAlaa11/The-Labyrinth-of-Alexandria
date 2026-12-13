package com.alexu.cse223.labyrinth.domain.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ShortestPathChaseStrategyTest {

    private final com.alexu.cse223.labyrinth.domain.model.Maze maze = TestMazes.of(
            "#######",
            "#S....#",
            "#.....#",
            "#.....#",
            "#.....#",
            "#....E#",
            "#######");

    private final ShortestPathChaseStrategy strategy = new ShortestPathChaseStrategy();

    @Test
    void returnsTheFirstStepOnTheShortestPath() {
        Position self = new Position(1, 2);
        MovementContext ctx = new MovementContext(
                self, new Position(4, 2), maze, Set.of(), new ScriptedRandom());

        assertEquals(new Position(2, 2), strategy.nextPosition(ctx));
    }

    @Test
    void routesAroundAnOccupiedCellAndReturnsOnlyALegalStep() {
        Position self = new Position(3, 2);
        Position occupied = new Position(4, 2);
        MovementContext ctx = new MovementContext(
                self, new Position(5, 2), maze, Set.of(occupied), new ScriptedRandom());

        Position next = strategy.nextPosition(ctx);
        assertEquals(new Position(3, 1), next); // UP is first in Maze.neighbors() order.
        assertTrue(ctx.legalMoves().contains(next));
        assertTrue(!next.equals(occupied));
    }

    @Test
    void recalculatesTheShortestRouteAfterAnOccupiedCellBecomesFree() {
        Position self = new Position(3, 2);
        Position hero = new Position(5, 2);
        MovementContext blocked = new MovementContext(
                self, hero, maze, Set.of(new Position(4, 2)), new ScriptedRandom());
        MovementContext clear = new MovementContext(
                self, hero, maze, Set.of(), new ScriptedRandom());

        assertEquals(new Position(3, 1), strategy.nextPosition(blocked));
        assertEquals(new Position(4, 2), strategy.nextPosition(clear));
    }

    @Test
    void staysWhenNoRouteExists() {
        Position self = new Position(3, 2);
        Set<Position> occupied = Set.of(
                new Position(3, 1), new Position(3, 3), new Position(2, 2), new Position(4, 2));
        MovementContext ctx = new MovementContext(
                self, new Position(5, 2), maze, occupied, new ScriptedRandom());

        assertEquals(self, strategy.nextPosition(ctx));
    }

    @Test
    void canMoveDirectlyOntoAnEntranceWhenTheHeroIsThere() {
        Position self = new Position(2, 1);
        Position heroOnEntrance = new Position(1, 1);
        MovementContext ctx = new MovementContext(
                self, heroOnEntrance, maze, Set.of(), new ScriptedRandom());

        assertEquals(heroOnEntrance, strategy.nextPosition(ctx));
        assertTrue(ctx.legalMoves().contains(heroOnEntrance));
    }

    @Test
    void canApproachAnEntranceUsingLegalIntermediateSteps() {
        Position self = new Position(4, 1);
        Position heroOnEntrance = new Position(1, 1);
        MovementContext ctx = new MovementContext(
                self, heroOnEntrance, maze, Set.of(), new ScriptedRandom());

        Position next = strategy.nextPosition(ctx);
        assertEquals(new Position(3, 1), next);
        assertTrue(ctx.legalMoves().contains(next));
    }
}
