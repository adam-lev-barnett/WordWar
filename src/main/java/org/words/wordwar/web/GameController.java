package org.words.wordwar.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.words.wordwar.service.GameService;
import org.words.wordwar.web.dto.CreateGameRequest;
import org.words.wordwar.web.dto.GameStateResponse;
import org.words.wordwar.web.dto.MoveRequest;

import java.util.Map;
import java.util.UUID;

/**
 * REST endpoints for playing a game. After a successful move, GameService also pushes the new state
 * over WebSocket to /topic/games/{gameId}.
 * The player is identified by the X-Player header (their username) until real login is added.
 */
@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, UUID> createGame(@RequestBody CreateGameRequest request) {
        return Map.of("gameId", gameService.createGame(request));
    }

    @GetMapping("/{gameId}")
    public GameStateResponse getGame(@PathVariable UUID gameId) {
        return gameService.getGameState(gameId);
    }

    @PostMapping("/{gameId}/moves")
    public GameStateResponse submitMove(@PathVariable UUID gameId,
                                        @RequestHeader("X-Player") String playerName,
                                        @RequestBody MoveRequest move) {
        return gameService.submitMove(gameId, playerName, move);
    }
}
