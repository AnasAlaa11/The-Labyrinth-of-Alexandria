package com.alexu.cse223.labyrinth.api;

import com.alexu.cse223.labyrinth.api.dto.GameHudResponse;
import com.alexu.cse223.labyrinth.api.dto.GameMoveResponse;
import com.alexu.cse223.labyrinth.api.dto.GameStateResponse;
import com.alexu.cse223.labyrinth.api.dto.MoveRequest;
import com.alexu.cse223.labyrinth.api.dto.StartGameRequest;
import com.alexu.cse223.labyrinth.facade.GameEventView;
import com.alexu.cse223.labyrinth.facade.GameFacade;
import com.alexu.cse223.labyrinth.facade.GameHudView;
import com.alexu.cse223.labyrinth.facade.GameMoveView;
import com.alexu.cse223.labyrinth.facade.GameStateView;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameFacade gameFacade;

    /**
     * Creates the REST controller with its application-layer entry point.
     * @param gameFacade facade that owns game operations and domain-to-view mapping
     */
    public GameController(GameFacade gameFacade) {
        this.gameFacade = gameFacade;
    }

    /**
     * Starts a game and returns its initial state with a {@code Location} header.
     * @param request player, maze, level and optional seed values
     * @return 201 response containing the created game's REST representation
     * @throws com.alexu.cse223.labyrinth.facade.InvalidRequestException if a required value is blank
     * @throws com.alexu.cse223.labyrinth.facade.ResourceNotFoundException if the maze or level is unknown
     */
    @PostMapping
    public ResponseEntity<GameStateResponse> createGame(@RequestBody StartGameRequest request) {
        GameStateView game = gameFacade.startGame(
                request.playerName(), request.mazeId(), request.resolvedLevel(), request.seed());
        URI location = URI.create("/api/games/" + game.id());
        return ResponseEntity.created(location).body(toResponse(game));
    }

    /**
     * Returns the current server-authoritative state of one game.
     * @param id game identifier from the resource path
     * @return current maze, hero, enemy, gem, turn and lifecycle state
     * @throws com.alexu.cse223.labyrinth.facade.ResourceNotFoundException if no game has this identifier
     */
    @GetMapping("/{id}")
    public GameStateResponse getGame(@PathVariable String id) {
        return toResponse(gameFacade.getGame(id));
    }

    /**
     * Reads the current HUD view from the application facade and maps it to the REST contract.
     *
     * @param id identifier of the game whose HUD is requested
     * @return the event-fed HUD response including the current level identifier
     */
    @GetMapping("/{id}/hud")
    public GameHudResponse getHud(@PathVariable String id) {
        GameHudView hud = gameFacade.getHud(id);
        GameHudResponse.ScoreResponse score = new GameHudResponse.ScoreResponse(
                hud.score().gemsCollected(),
                hud.score().turns(),
                hud.score().livesRemaining(),
                hud.score().elapsedSeconds());
        GameStateResponse.PositionResponse position = new GameStateResponse.PositionResponse(
                hud.position().x(), hud.position().y());
        return new GameHudResponse(
                hud.gameId(), hud.playerName(), hud.levelId(), hud.status(), hud.lives(), position,
                hud.bearing(), hud.gems(), hud.turns(), score);
    }

    /**
     * Applies one requested turn and returns the resulting state together with emitted events.
     * @param id game identifier from the resource path
     * @param request requested movement direction
     * @return post-turn state and events produced by the accepted move
     * @throws com.alexu.cse223.labyrinth.facade.InvalidRequestException if the direction or move is invalid
     * @throws com.alexu.cse223.labyrinth.facade.ResourceNotFoundException if no game has this identifier
     * @throws com.alexu.cse223.labyrinth.facade.ConflictException if the game is already finished
     */
    @PostMapping("/{id}/moves")
    public GameMoveResponse move(
            @PathVariable String id,
            @RequestBody MoveRequest request) {
        GameMoveView moved = gameFacade.move(id, request.direction());
        return new GameMoveResponse(
                toResponse(moved.state()),
                moved.events().stream().map(GameController::toResponse).toList());
    }

    /**
     * Rebuilds a game from its original setup while retaining its resource identifier.
     * @param id game identifier from the resource path
     * @return newly initialized state at turn zero
     * @throws com.alexu.cse223.labyrinth.facade.ResourceNotFoundException if no game has this identifier
     */
    @PostMapping("/{id}/restart")
    public GameStateResponse restart(@PathVariable String id) {
        return toResponse(gameFacade.restart(id));
    }

    /**
     * Removes a game and returns the REST contract's empty 204 response.
     * @param id game identifier from the resource path
     * @return empty response with status 204
     * @throws com.alexu.cse223.labyrinth.facade.ResourceNotFoundException if no game has this identifier
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGame(@PathVariable String id) {
        gameFacade.deleteGame(id);
        return ResponseEntity.noContent().build();
    }

    private static GameStateResponse toResponse(GameStateView game) {
        GameStateResponse.HeroResponse hero = new GameStateResponse.HeroResponse(
                game.hero().x(), game.hero().y(), game.hero().lives(), game.hero().gemsCollected());
        List<GameStateResponse.EnemyResponse> enemies = game.enemies().stream()
                .map(enemy -> new GameStateResponse.EnemyResponse(
                        enemy.id(),
                        new GameStateResponse.PositionResponse(
                                enemy.position().x(), enemy.position().y())))
                .toList();
        List<GameStateResponse.PositionResponse> gems = game.gems().stream()
                .map(position -> new GameStateResponse.PositionResponse(position.x(), position.y()))
                .toList();
        List<List<String>> tiles = game.maze().tiles().stream()
                .map(List::copyOf)
                .toList();
        GameStateResponse.MazeResponse maze = new GameStateResponse.MazeResponse(
                game.maze().id(), game.maze().name(), game.maze().width(), game.maze().height(), tiles);
        return new GameStateResponse(
                game.id(), game.playerName(), game.levelId(), game.seed(), game.status(), game.turn(),
                hero, enemies, gems, maze);
    }

    private static GameMoveResponse.GameEventResponse toResponse(GameEventView event) {
        return new GameMoveResponse.GameEventResponse(event.type(), event.turn(), event.data());
    }
}
