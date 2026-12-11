package com.alexu.cse223.labyrinth.facade;

import com.alexu.cse223.labyrinth.domain.creation.GameSessionBuilder;
import com.alexu.cse223.labyrinth.domain.creation.MazeCatalogue;
import com.alexu.cse223.labyrinth.domain.engine.GameEngine;
import com.alexu.cse223.labyrinth.domain.engine.TurnResult;
import com.alexu.cse223.labyrinth.domain.events.DomainEvent;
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
import com.alexu.cse223.labyrinth.domain.model.Score;
import com.alexu.cse223.labyrinth.domain.port.GameRepository;
import com.alexu.cse223.labyrinth.domain.strategy.LevelDefinition;
import com.alexu.cse223.labyrinth.domain.strategy.LevelRegistry;
import com.alexu.cse223.labyrinth.observer.HudProjector;
import com.alexu.cse223.labyrinth.observer.HudProjector.Projection;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private final HudProjector hudProjector;

    /**
     * Creates the application facade from domain and infrastructure collaborators.
     * @param mazeCatalogue validated maze catalogue
     * @param levelRegistry selectable difficulty definitions
     * @param gameRepository live session store
     * @param sessionBuilderSupplier supplier of fresh session builders
     * @param gameConfig gem-spawn settings applied to new games
     * @param gameEngine owner of turn execution
     * @param clock time source for score calculations
     * @param eventPublisher publisher for lifecycle events
     * @param hudProjector observer-maintained HUD projection
     */
    public GameFacade(
            MazeCatalogue mazeCatalogue,
            LevelRegistry levelRegistry,
            GameRepository gameRepository,
            Supplier<GameSessionBuilder> sessionBuilderSupplier,
            GameConfig gameConfig,
            GameEngine gameEngine,
            Clock clock,
            EventPublisher eventPublisher,
            HudProjector hudProjector) {
        this.mazeCatalogue = Objects.requireNonNull(mazeCatalogue, "mazeCatalogue");
        this.levelRegistry = Objects.requireNonNull(levelRegistry, "levelRegistry");
        this.gameRepository = Objects.requireNonNull(gameRepository, "gameRepository");
        this.sessionBuilderSupplier = Objects.requireNonNull(sessionBuilderSupplier, "sessionBuilderSupplier");
        this.gameConfig = Objects.requireNonNull(gameConfig, "gameConfig");
        this.gameEngine = Objects.requireNonNull(gameEngine, "gameEngine");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
        this.hudProjector = Objects.requireNonNull(hudProjector, "hudProjector");
    }

    /**
     * Returns summaries for every maze available to new games.
     * @return immutable maze summaries containing identifiers, names and dimensions
     */
    public List<MazeSummary> listMazes() {
        return mazeCatalogue.all().stream()
                .map(maze -> new MazeSummary(maze.id(), maze.name(), maze.width(), maze.height()))
                .toList();
    }

    /**
     * Returns every level registered with the application, in the registry's stable order.
     *
     * @return immutable summaries containing each level's identifier, display name and configured enemy count
     */
    public List<LevelSummary> listLevels() {
        return levelRegistry.all().stream()
                .map(level -> new LevelSummary(level.id(), level.displayName(), level.enemyCount()))
                .toList();
    }

    /**
     * Creates, stores and announces a game using the selected maze and level.
     * @param playerName display name retained for the session
     * @param mazeId identifier of a maze in the loaded catalogue
     * @param levelId identifier of a registered movement level
     * @param seed optional deterministic random seed; when absent the configured seed provider is used
     * @return initial immutable view of the stored game
     * @throws InvalidRequestException if a required string is blank
     * @throws ResourceNotFoundException if the maze or level identifier is unknown
     */
    public GameStateView startGame(String playerName, String mazeId, String levelId, Long seed) {
        requireText(playerName, "playerName");
        requireText(mazeId, "mazeId");
        requireText(levelId, "level");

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
        return getGame(id);
    }

    /**
     * Parses and applies one move, returning the resulting state and that turn's events.
     * @param id identifier of the game to advance
     * @param direction case-insensitive direction name accepted by {@link Direction#parse(String)}
     * @return immutable state and event views after the accepted turn
     * @throws InvalidRequestException if the direction is unknown or the move hits a wall or boundary
     * @throws ResourceNotFoundException if the game identifier is unknown
     * @throws ConflictException if the game has already ended
     */
    public GameMoveView move(String id, String direction) {
        GameSession session = findGame(id);
        Direction parsed;
        try {
            parsed = Direction.parse(direction);
        } catch (IllegalArgumentException exception) {
            throw new InvalidRequestException(exception.getMessage());
        }
        TurnResult result;
        try {
            result = gameEngine.play(session, parsed);
        } catch (IllegalMoveException exception) {
            throw new InvalidRequestException(exception.getMessage());
        } catch (GameFinishedException exception) {
            throw new ConflictException(exception.getMessage());
        }
        return new GameMoveView(
                getGame(id),
                result.events().stream().map(GameFacade::toEventView).toList());
    }

    /**
     * Replaces a game's mutable session with a fresh session built from its original setup.
     * @param id identifier of the game to restart
     * @return initial state for the restarted game, retaining its resource id and seed
     * @throws ResourceNotFoundException if the game or its previously selected level is unavailable
     */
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

    /**
     * Deletes a live session and publishes an event so observers can discard their projections.
     * @param id identifier of the game to remove
     * @throws ResourceNotFoundException if the game identifier is unknown
     */
    public void deleteGame(String id) {
        GameSession deleted = gameRepository.deleteById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Game '" + id + "' was not found"));
        eventPublisher.publish(new GameDeleted(deleted.id(), deleted.turn()));
    }

    /**
     * Builds a read-only view of the authoritative session state for the REST boundary.
     * @param id identifier of the game to inspect
     * @return immutable view of the hero, maze, enemies, gems, status and turn
     * @throws ResourceNotFoundException if the game identifier is unknown
     */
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

    /**
     * Returns the current event-fed HUD projection and the session's elapsed score snapshot.
     *
     * @param id identifier of the game whose HUD is requested
     * @return immutable HUD view including the level identity established by {@code GameStarted}
     * @throws ResourceNotFoundException if the game does not exist
     * @throws IllegalStateException if the observer has no projection for the existing game
     */
    public GameHudView getHud(String id) {
        GameSession session = findGame(id);
        Projection projection = hudProjector.find(id)
                .orElseThrow(() -> new IllegalStateException("HUD projection is missing for game '" + id + "'"));
        Score score = session.score(clock.instant());
        return new GameHudView(
                projection.gameId(),
                projection.playerName(),
                projection.levelId(),
                projection.status(),
                projection.lives(),
                toView(projection.position()),
                projection.bearing(),
                projection.gems(),
                projection.turns(),
                new GameHudView.ScoreView(
                        score.gemsCollected(),
                        score.turns(),
                        score.livesRemaining(),
                        score.elapsed().toSeconds()));
    }

    private static GameEventView toEventView(DomainEvent event) {
        Map<String, Object> data = new LinkedHashMap<>();
        event.describe().forEach((key, value) -> {
            if (!key.equals("gameId") && !key.equals("turn")) {
                data.put(key, toEventValue(value));
            }
        });
        return new GameEventView(event.type(), event.turn(), data);
    }

    private static Object toEventValue(Object value) {
        if (value instanceof Position position) {
            // LinkedHashMap, not Map.of: Map.of has a per-JVM random order, which would make the JSON
            // key order ("x" before "y") change between runs.
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("x", position.x());
            point.put("y", position.y());
            return point;
        }
        if (value instanceof Score score) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("gemsCollected", score.gemsCollected());
            result.put("turns", score.turns());
            result.put("livesRemaining", score.livesRemaining());
            result.put("elapsedSeconds", score.elapsed().toSeconds());
            return result;
        }
        if (value instanceof Enum<?> enumValue) {
            return enumValue.name();
        }
        if (value instanceof List<?> values) {
            return values.stream().map(GameFacade::toEventValue).toList();
        }
        return value;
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
