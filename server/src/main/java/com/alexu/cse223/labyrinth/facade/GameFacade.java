package com.alexu.cse223.labyrinth.facade;

import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import com.alexu.cse223.labyrinth.domain.engine.GameEngine;
import com.alexu.cse223.labyrinth.domain.events.EventPublisher;
import com.alexu.cse223.labyrinth.domain.events.GameDeleted;
import com.alexu.cse223.labyrinth.domain.model.CellType;
import com.alexu.cse223.labyrinth.domain.model.Direction;
import com.alexu.cse223.labyrinth.domain.model.GameConfig;
import com.alexu.cse223.labyrinth.domain.model.GameFinishedException;
import com.alexu.cse223.labyrinth.domain.model.GameSession;
import com.alexu.cse223.labyrinth.domain.model.IllegalMoveException;
import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.Position;
import com.alexu.cse223.labyrinth.domain.port.GameRepository;
import com.alexu.cse223.labyrinth.domain.strategy.LevelDefinition;
import com.alexu.cse223.labyrinth.domain.strategy.LevelRegistry;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

public final class GameFacade {

    private final MazeCatalogue mazeCatalogue;
    private final LevelRegistry levelRegistry;
    private final GameRepository gameRepository;
    private final Supplier<GameSessionBuilder> sessionBuilderSupplier;
    private final GameConfig gameConfig;
    private final GameEngine gameEngine;
    private final Clock clock;
    private final EventPublisher eventPublisher;

    public GameFacade(
            MazeCatalogue mazeCatalogue,
            LevelRegistry levelRegistry,
            GameRepository gameRepository,
            Supplier<GameSessionBuilder> sessionBuilderSupplier,
            GameConfig gameConfig,
            GameEngine gameEngine,
            Clock clock,
            EventPublisher eventPublisher) {
        this.mazeCatalogue = Objects.requireNonNull(mazeCatalogue, "mazeCatalogue");
        this.levelRegistry = Objects.requireNonNull(levelRegistry, "levelRegistry");
        this.gameRepository = Objects.requireNonNull(gameRepository, "gameRepository");
        this.sessionBuilderSupplier = Objects.requireNonNull(sessionBuilderSupplier, "sessionBuilderSupplier");
        this.gameConfig = Objects.requireNonNull(gameConfig, "gameConfig");
        this.gameEngine = Objects.requireNonNull(gameEngine, "gameEngine");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
    }

    public List<MazeSummary> listMazes() {
        return mazeCatalogue.all().stream()
                .map(maze -> new MazeSummary(maze.id(), maze.name(), maze.width(), maze.height()))
                .toList();
    }

    public GameCreated startGame(String playerName, String mazeId, String levelId, Long seed) {
        requireText(playerName, "playerName");
        requireText(mazeId, "mazeId");
        requireText(levelId, "levelId");

        Maze maze = mazeCatalogue.find(mazeId)
                .orElseThrow(() -> new ResourceNotFoundException("Maze '" + mazeId + "' was not found"));
        LevelDefinition level = levelRegistry.find(levelId)
                .orElseThrow(() -> new ResourceNotFoundException("Level '" + levelId + "' was not found"));

        String id = UUID.randomUUID().toString();
        GameSession session = Objects.requireNonNull(sessionBuilderSupplier.get(), "session builder")
                .withId(id)
                .withPlayerName(playerName)
                .withMaze(maze)
                .withLevel(level)
                .withSeed(seed)
                .withConfig(gameConfig)
                .build();
        gameRepository.save(session);
        gameEngine.start(session);
        return new GameCreated(id);
    }

    public GameStateView move(String id, String direction) {
        GameSession session = findGame(id);
        Direction parsed;
        try {
            parsed = Direction.parse(direction);
        } catch (IllegalArgumentException exception) {
            throw new InvalidRequestException(exception.getMessage());
        }
        try {
            gameEngine.play(session, parsed);
        } catch (IllegalMoveException exception) {
            throw new InvalidRequestException(exception.getMessage());
        } catch (GameFinishedException exception) {
            throw new ConflictException(exception.getMessage());
        }
        return getGame(id);
    }

    public GameStateView restart(String id) {
        GameSession previous = findGame(id);
        LevelDefinition level = levelRegistry.find(previous.setup().levelId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Level '" + previous.setup().levelId() + "' was not found"));
        GameSession restarted = Objects.requireNonNull(sessionBuilderSupplier.get(), "session builder")
                .withId(previous.id())
                .withPlayerName(previous.setup().playerName())
                .withMaze(previous.maze())
                .withLevel(level)
                .withSeed(previous.setup().seed())
                .withConfig(previous.config())
                .build();
        if (!gameRepository.replace(restarted)) {
            throw new ResourceNotFoundException("Game '" + id + "' was not found");
        }
        gameEngine.start(restarted);
        return getGame(id);
    }

    public void deleteGame(String id) {
        GameSession deleted = gameRepository.deleteById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Game '" + id + "' was not found"));
        eventPublisher.publish(new GameDeleted(deleted.id(), deleted.turn()));
    }

    public GameStateView getGame(String id) {
        GameSession session = findGame(id);
        Maze maze = session.maze();
        return new GameStateView(
                session.id(),
                session.setup().playerName(),
                session.setup().levelId(),
                session.setup().seed(),
                session.status().name(),
                session.turn(),
                new GameStateView.HeroView(
                        session.hero().position().x(),
                        session.hero().position().y(),
                        session.hero().lives(),
                        session.hero().gemsCollected()),
                session.enemies().stream()
                        .map(enemy -> new GameStateView.EnemyView(
                                enemy.id(), toView(enemy.position())))
                        .toList(),
                session.gems().stream()
                        .map(gem -> toView(gem.position()))
                        .toList(),
                toView(maze));
    }

    public GameHudView getHud(String id) {
        GameSession session = findGame(id);
        var score = session.score(clock.instant());
        return new GameHudView(
                session.id(),
                session.setup().playerName(),
                session.status().name(),
                new GameHudView.ScoreView(
                        score.gemsCollected(),
                        score.turns(),
                        score.livesRemaining(),
                        score.elapsed().toSeconds()));
    }

    private GameSession findGame(String id) {
        return gameRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Game '" + id + "' was not found"));
    }

    private static GameStateView.PositionView toView(Position position) {
        return new GameStateView.PositionView(position.x(), position.y());
    }

    private static GameStateView.MazeView toView(Maze maze) {
        List<List<String>> tiles = new ArrayList<>(maze.height());
        for (int y = 0; y < maze.height(); y++) {
            List<String> row = new ArrayList<>(maze.width());
            for (int x = 0; x < maze.width(); x++) {
                CellType cellType = maze.typeAt(new Position(x, y));
                row.add(cellType.name());
            }
            tiles.add(List.copyOf(row));
        }
        return new GameStateView.MazeView(
                maze.id(), maze.name(), maze.width(), maze.height(), List.copyOf(tiles));
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(field + " must not be blank");
        }
    }
}
