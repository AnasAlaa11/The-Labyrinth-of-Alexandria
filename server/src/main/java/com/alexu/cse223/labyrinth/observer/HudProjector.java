package com.alexu.cse223.labyrinth.observer;

import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
import com.alexu.cse223.labyrinth.domain.events.GameDeleted;
import com.alexu.cse223.labyrinth.domain.events.GameEnded;
import com.alexu.cse223.labyrinth.domain.events.GameObserver;
import com.alexu.cse223.labyrinth.domain.events.GameStarted;
import com.alexu.cse223.labyrinth.domain.events.GemCollected;
import com.alexu.cse223.labyrinth.domain.events.HeroMoved;
import com.alexu.cse223.labyrinth.domain.events.LifeLost;
import com.alexu.cse223.labyrinth.domain.events.TeleportedThroughLoophole;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.Direction;
import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public final class HudProjector implements GameObserver {

    private final Function<String, Maze> mazeLookup;
    private final ConcurrentHashMap<String, Projection> projections = new ConcurrentHashMap<>();

    /**
     * Creates an observer that resolves maze topology when computing compass updates.
     * @param mazeLookup lookup from maze id to its validated maze
     */
    public HudProjector(Function<String, Maze> mazeLookup) {
        this.mazeLookup = Objects.requireNonNull(mazeLookup, "mazeLookup");
    }

    /**
     * Applies a published domain fact to the event-fed HUD projection.
     *
     * @param event domain event to project
     */
    @Override
    public void onEvent(DomainEvent event) {
        Objects.requireNonNull(event, "event");
        if (event instanceof GameStarted started) {
            Maze maze = Objects.requireNonNull(mazeLookup.apply(started.mazeId()), "maze");
            projections.put(started.gameId(), new Projection(
                    started.gameId(),
                    started.playerName(),
                    started.levelId(),
                    GameStatus.IN_PROGRESS.name(),
                    started.lives(),
                    started.hero(),
                    bearing(maze, started.hero()),
                    0,
                    started.turn(),
                    started.mazeId()));
        } else if (event instanceof GameDeleted deleted) {
            projections.remove(deleted.gameId());
        } else {
            projections.computeIfPresent(event.gameId(), (gameId, current) -> apply(current, event));
        }
    }

    /**
     * Finds the latest event-derived projection for a live game.
     * @param gameId identifier of the game to inspect
     * @return current projection, or empty if no start event was processed or the game was deleted
     */
    public Optional<Projection> find(String gameId) {
        return Optional.ofNullable(gameId == null ? null : projections.get(gameId));
    }

    private Projection apply(Projection current, DomainEvent event) {
        if (event instanceof HeroMoved moved) {
            return withPosition(current, moved.to(), moved.turn());
        }
        if (event instanceof TeleportedThroughLoophole teleported) {
            return withPosition(current, teleported.to(), teleported.turn());
        }
        if (event instanceof LifeLost lost) {
            Projection positioned = withPosition(current, lost.respawn(), lost.turn());
            return new Projection(
                    positioned.gameId(), positioned.playerName(), positioned.levelId(), positioned.status(),
                    lost.livesRemaining(), positioned.position(), positioned.bearing(),
                    positioned.gems(), positioned.turns(), positioned.mazeId());
        }
        if (event instanceof GemCollected collected) {
            return new Projection(
                    current.gameId(), current.playerName(), current.levelId(), current.status(),
                    collected.livesRemaining(), current.position(), current.bearing(),
                    collected.gemsCollected(), collected.turn(), current.mazeId());
        }
        if (event instanceof GameEnded ended) {
            return new Projection(
                    current.gameId(), current.playerName(), current.levelId(), ended.result().name(),
                    current.lives(), current.position(), current.bearing(),
                    current.gems(), ended.turn(), current.mazeId());
        }
        return current;
    }

    private Projection withPosition(Projection current, Position position, int turn) {
        Maze maze = Objects.requireNonNull(mazeLookup.apply(current.mazeId()), "maze");
        return new Projection(
                current.gameId(), current.playerName(), current.levelId(), current.status(),
                current.lives(), position, bearing(maze, position), current.gems(), turn,
                current.mazeId());
    }

    private static String bearing(Maze maze, Position from) {
        if (maze.exits().contains(from)) {
            return "ARRIVED";
        }
        Queue<Position> frontier = new ArrayDeque<>();
        Map<Position, Direction> firstDirection = new HashMap<>();
        Set<Position> visited = new HashSet<>();
        frontier.add(from);
        visited.add(from);
        while (!frontier.isEmpty()) {
            Position current = frontier.remove();
            for (Position neighbor : maze.neighbors(current)) {
                if (visited.contains(neighbor) || !isSafeToWalk(maze.typeAt(neighbor))) {
                    continue;
                }
                Position destination = maze.partnerOf(neighbor).orElse(neighbor);
                Direction first = current.equals(from)
                        ? directionBetween(from, neighbor)
                        : firstDirection.get(current);
                if (maze.exits().contains(destination)) {
                    return compass(first);
                }
                if (visited.add(destination)) {
                    firstDirection.put(destination, first);
                    frontier.add(destination);
                }
            }
        }
        throw new IllegalStateException("no walkable route from " + from + " to an exit in maze '" + maze.id() + "'");
    }

    /** The compass must never point at a cell that costs a life: walls are blocked and so are wells. */
    private static boolean isSafeToWalk(CellType type) {
        return type.isHeroWalkable() && type != CellType.WELL;
    }

    private static Direction directionBetween(Position from, Position to) {
        for (Direction direction : Direction.values()) {
            if (from.translate(direction).equals(to)) {
                return direction;
            }
        }
        throw new IllegalArgumentException("positions are not adjacent: " + from + " and " + to);
    }

    private static String compass(Direction direction) {
        return switch (direction) {
            case UP -> "NORTH";
            case DOWN -> "SOUTH";
            case LEFT -> "WEST";
            case RIGHT -> "EAST";
        };
    }

    /** Immutable HUD state; the level identity is retained for the full game lifecycle. */
    public record Projection(
            String gameId,
            String playerName,
            String levelId,
            String status,
            int lives,
            Position position,
            String bearing,
            int gems,
            int turns,
            String mazeId) {
    }
}
