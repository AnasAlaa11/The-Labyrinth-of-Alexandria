package com.alexu.cse223.labyrinth.api;

import com.alexu.cse223.labyrinth.api.dto.GameCreatedResponse;
import com.alexu.cse223.labyrinth.api.dto.GameHudResponse;
import com.alexu.cse223.labyrinth.api.dto.GameStateResponse;
import com.alexu.cse223.labyrinth.api.dto.MoveRequest;
import com.alexu.cse223.labyrinth.api.dto.StartGameRequest;
import com.alexu.cse223.labyrinth.facade.GameCreated;
import com.alexu.cse223.labyrinth.facade.GameFacade;
import com.alexu.cse223.labyrinth.facade.GameHudView;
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

    public GameController(GameFacade gameFacade) {
        this.gameFacade = gameFacade;
    }

    @PostMapping
    public ResponseEntity<GameCreatedResponse> createGame(@RequestBody StartGameRequest request) {
        GameCreated created = gameFacade.startGame(
                request.playerName(), request.mazeId(), request.levelId(), request.seed());
        URI location = URI.create("/api/games/" + created.id());
        return ResponseEntity.created(location).body(new GameCreatedResponse(created.id()));
    }

    @GetMapping("/{id}")
    public GameStateResponse getGame(@PathVariable String id) {
        return toResponse(gameFacade.getGame(id));
    }

    @GetMapping("/{id}/hud")
    public GameHudResponse getHud(@PathVariable String id) {
        GameHudView hud = gameFacade.getHud(id);
        GameHudResponse.ScoreResponse score = new GameHudResponse.ScoreResponse(
                hud.score().gemsCollected(),
                hud.score().turns(),
                hud.score().livesRemaining(),
                hud.score().elapsedSeconds());
        return new GameHudResponse(hud.gameId(), hud.playerName(), hud.status(), score);
    }

    @PostMapping("/{id}/moves")
    public GameStateResponse move(
            @PathVariable String id,
            @RequestBody MoveRequest request) {
        return toResponse(gameFacade.move(id, request.direction()));
    }

    @PostMapping("/{id}/restart")
    public GameStateResponse restart(@PathVariable String id) {
        return toResponse(gameFacade.restart(id));
    }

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
}
