package com.alexu.cse223.labyrinth.domain.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alexu.cse223.labyrinth.domain.model.MovementContext;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.infrastructure.SeededRandomSource;
import com.alexu.cse223.labyrinth.support.ScriptedRandom;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RandomWalkStrategyTest {

    private final com.alexu.cse223.labyrinth.domain.model.Maze maze = TestMazes.of(
            "#######",
            "#S....#",
            "#.....#",
            "#....E#",
            "#######");
    private final RandomWalkStrategy strategy = new RandomWalkStrategy();

    @Test
    void picksTheLegalNeighbourSelectedByTheRandomSource() {
        Position self = new Position(3, 2);
        ScriptedRandom random = new ScriptedRandom().ints(1);
        MovementContext ctx = new MovementContext(self, new Position(1, 1), maze, Set.of(), random);
        assertEquals(new Position(3, 3), strategy.nextPosition(ctx));
        assertEquals(1, random.draws);
    }

    @Test
    void neverChoosesAnOccupiedCell() {
        Position self = new Position(3, 2);
        ScriptedRandom random = new ScriptedRandom().ints(1);
        MovementContext ctx = new MovementContext(self, new Position(1, 1), maze,
                Set.of(new Position(3, 3)), random);
        assertEquals(new Position(2, 2), strategy.nextPosition(ctx));
    }

    @Test
    void staysWithoutDrawingWhenBoxedIn() {
        Position self = new Position(4, 3);
        ScriptedRandom random = new ScriptedRandom();
        MovementContext ctx = new MovementContext(self, new Position(1, 1), maze,
                Set.of(new Position(4, 2), new Position(3, 3)), random);
        assertEquals(self, strategy.nextPosition(ctx));
        assertEquals(0, random.draws);
    }

    @Test
    void withARealSeedItOnlyEverStepsToLegalCells() {
        SeededRandomSource random = new SeededRandomSource(99);
        Position pos = new Position(3, 2);
        Set<Position> visited = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            MovementContext ctx = new MovementContext(pos, new Position(1, 1), maze, Set.of(), random);
            Position next = strategy.nextPosition(ctx);
            assertEquals(1, pos.manhattan(next));
            assertEquals(true, ctx.legalMoves().contains(next));
            visited.add(next);
            pos = next;
        }
        assertEquals(true, visited.size() > 3);
    }
}
