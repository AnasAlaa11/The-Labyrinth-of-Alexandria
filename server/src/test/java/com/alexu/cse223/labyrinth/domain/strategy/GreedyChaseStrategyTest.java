package com.alexu.cse223.labyrinth.domain.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GreedyChaseStrategyTest {

    private final com.alexu.cse223.labyrinth.domain.model.Maze maze = TestMazes.of(
            "#######",
            "#S....#",
            "#.....#",
            "#.....#",
            "#.....#",
            "#....E#",
            "#######");

    @Test
    void followsTheFirstBestReducingMoveInLegalDirectionOrder() {
        Position self = new Position(2, 2);
        Position hero = new Position(3, 3);
        ScriptedRandom random = new ScriptedRandom();
        MovementContext ctx = new MovementContext(self, hero, maze, Set.of(), random);

        assertEquals(new Position(2, 3), new GreedyChaseStrategy(2).nextPosition(ctx));
        assertEquals(0, random.draws);
    }

    @Test
    void treatsTheRadiusBoundaryAsInsideTheSensingRange() {
        Position self = new Position(2, 2);
        Position hero = new Position(4, 2); // Manhattan distance is exactly two.
        ScriptedRandom random = new ScriptedRandom().ints(0);
        MovementContext ctx = new MovementContext(self, hero, maze, Set.of(), random);

        assertEquals(new Position(3, 2), new GreedyChaseStrategy(2).nextPosition(ctx));
        assertEquals(0, random.draws);
    }

    @Test
    void outsideTheRadiusUsesTheSessionRandomSource() {
        Position self = new Position(2, 2);
        Position hero = new Position(5, 2);
        ScriptedRandom random = new ScriptedRandom().ints(2);
        MovementContext ctx = new MovementContext(self, hero, maze, Set.of(), random);

        assertEquals(new Position(1, 2), new GreedyChaseStrategy(2).nextPosition(ctx));
        assertEquals(1, random.draws);
    }

    @Test
    void choosesTheClosestLegalMoveInsteadOfFreezingWhenTheDirectChaseIsBlocked() {
        Position self = new Position(2, 2);
        Position hero = new Position(3, 2);
        ScriptedRandom random = new ScriptedRandom().ints(0);
        MovementContext ctx = new MovementContext(self, hero, maze, Set.of(hero), random);

        assertEquals(new Position(2, 1), new GreedyChaseStrategy(3).nextPosition(ctx));
        assertEquals(0, random.draws);
    }

    @Test
    void staysWithoutDrawingWhenThereAreNoLegalMoves() {
        Position self = new Position(3, 2);
        Set<Position> occupied = Set.of(
                new Position(3, 1), new Position(3, 3), new Position(2, 2), new Position(4, 2));
        ScriptedRandom random = new ScriptedRandom();
        MovementContext ctx = new MovementContext(self, new Position(5, 2), maze, occupied, random);

        assertEquals(self, new GreedyChaseStrategy(0).nextPosition(ctx));
        assertEquals(0, random.draws);
    }

    @Test
    void rejectsNegativeSensingRadius() {
        assertThrows(IllegalArgumentException.class, () -> new GreedyChaseStrategy(-1));
    }
}
