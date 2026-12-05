package com.alexu.cse223.labyrinth.domain.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.support.TestMazes;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PathFinderTest {

    private final Maze openMaze = TestMazes.of(
            "#######",
            "#S....#",
            "#.....#",
            "#.....#",
            "#.....#",
            "#....E#",
            "#######");

    @Test
    void returnsAPathThatIncludesBothEndpoints() {
        Position from = new Position(1, 2);
        Position to = new Position(4, 2);

        assertEquals(List.of(from, new Position(2, 2), new Position(3, 2), to),
                PathFinder.shortestPath(openMaze, from, to, Set.of()));
    }

    @Test
    void detoursAroundBlockedCellsWithoutMutatingTheBlockedSet() {
        Position from = new Position(1, 2);
        Position to = new Position(5, 2);
        Set<Position> blocked = new HashSet<>(Set.of(
                new Position(2, 2), new Position(3, 2), new Position(4, 2)));
        Set<Position> before = Set.copyOf(blocked);

        List<Position> path = PathFinder.shortestPath(openMaze, from, to, blocked);

        assertEquals(from, path.get(0));
        assertEquals(to, path.get(path.size() - 1));
        assertFalse(path.stream().anyMatch(blocked::contains));
        assertEquals(before, blocked);
        assertEquals(7, path.size());
    }

    @Test
    void choosesTheSameEqualLengthRouteUsingMazeNeighborOrder() {
        Position from = new Position(3, 3);
        Position to = new Position(3, 1);
        Set<Position> blocked = Set.of(new Position(3, 2));

        List<Position> expected = List.of(
                from,
                new Position(2, 3),
                new Position(2, 2),
                new Position(2, 1),
                to);
        assertEquals(expected, PathFinder.shortestPath(openMaze, from, to, blocked));
        assertEquals(expected, PathFinder.shortestPath(openMaze, from, to, blocked));
    }

    @Test
    void allowsTheEntranceAsAnOrdinaryEnemyPassableCell() {
        Position from = new Position(2, 1);
        Position entrance = new Position(1, 1);

        assertEquals(List.of(from, entrance), PathFinder.shortestPath(openMaze, from, entrance, Set.of()));
        assertEquals(List.of(from, new Position(2, 2), new Position(1, 2)),
                PathFinder.shortestPath(openMaze, from, new Position(1, 2), Set.of()));
    }

    @Test
    void targetCellIsExemptFromBlockedOnlyWhenItIsTheGoal() {
        Position from = new Position(2, 1);
        Position entrance = new Position(1, 1);

        assertEquals(List.of(from, entrance),
                PathFinder.shortestPath(openMaze, from, entrance, Set.of(entrance)));
    }

    @Test
    void doesNotTreatAWallAsAnExemptGoal() {
        Position from = new Position(2, 1);
        Position wall = new Position(0, 1);

        assertEquals(List.of(), PathFinder.shortestPath(openMaze, from, wall, Set.of()));
    }

    @Test
    void allowsAnExitAsAnOrdinaryEnemyPassableCell() {
        Position from = new Position(4, 5);
        Position exit = new Position(5, 5);

        assertEquals(List.of(from, exit), PathFinder.shortestPath(openMaze, from, exit, Set.of()));
    }

    @Test
    void doesNotExemptAWellEvenWhenItIsTheGoal() {
        Maze corridor = TestMazes.of(
                "#######",
                "#S.W.E#",
                "#######",
                "#######",
                "#######",
                "#######",
                "#######");

        assertEquals(List.of(), PathFinder.shortestPath(
                corridor, new Position(2, 1), new Position(3, 1), Set.of()));
    }

    @Test
    void doesNotExemptALoopholeEvenWhenItIsTheGoal() {
        Maze loopMaze = TestMazes.of(
                "#######",
                "#S1..E#",
                "#1....#",
                "#######",
                "#######",
                "#######",
                "#######");

        assertEquals(List.of(), PathFinder.shortestPath(
                loopMaze, new Position(3, 1), new Position(2, 1), Set.of()));
    }

    @Test
    void acceptsTheCurrentCellEvenWhenItAppearsInTheBlockedSet() {
        Position from = new Position(2, 2);
        Position to = new Position(4, 2);

        List<Position> path = PathFinder.shortestPath(openMaze, from, to, Set.of(from));

        assertEquals(from, path.get(0));
        assertEquals(to, path.get(path.size() - 1));
    }

    @Test
    void returnsEmptyWhenAllFirstStepsAreBlocked() {
        Position from = new Position(3, 2);
        Position to = new Position(5, 2);
        Set<Position> blocked = Set.of(
                new Position(3, 1), new Position(3, 3), new Position(2, 2), new Position(4, 2));

        assertEquals(List.of(), PathFinder.shortestPath(openMaze, from, to, blocked));
    }

    @Test
    void returnsASingletonWhenStartAndTargetAreEqual() {
        Position same = new Position(2, 2);

        assertEquals(List.of(same), PathFinder.shortestPath(openMaze, same, same, Set.of()));
    }

    @Test
    void rejectsEndpointsOutsideTheMaze() {
        assertThrows(IllegalArgumentException.class,
                () -> PathFinder.shortestPath(openMaze, new Position(-1, 2), new Position(2, 2), Set.of()));
        assertThrows(IllegalArgumentException.class,
                () -> PathFinder.shortestPath(openMaze, new Position(2, 2), new Position(7, 2), Set.of()));
    }

    @Test
    void treatsWellsAsForbiddenIntermediateCells() {
        Maze corridor = TestMazes.of(
                "#######",
                "#S.W.E#",
                "#######",
                "#######",
                "#######",
                "#######",
                "#######");

        assertEquals(List.of(), PathFinder.shortestPath(
                corridor, new Position(1, 1), new Position(5, 1), Set.of()));
    }
}
