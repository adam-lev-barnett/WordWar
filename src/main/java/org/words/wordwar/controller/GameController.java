package org.words.wordwar.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.words.wordwar.service.GameService;
import org.words.wordwar.dto.CreateGameRequest;
import org.words.wordwar.dto.ExchangeRequest;
import org.words.wordwar.dto.GameHistoryResponse;
import org.words.wordwar.dto.GameStateResponse;
import org.words.wordwar.dto.HandResponse;
import org.words.wordwar.dto.MoveRequest;

import java.security.Principal;
import java.util.Map;
import java.util.UUID;

/**
 * REST endpoints for playing a game. After a successful move, GameService also pushes the new state
 * over WebSocket to /topic/games/{gameId}.
 * The player is the logged-in user: the token's subject (SecurityConfig).
 */
@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    /** The logged-in user starts a game against the opponent named in the request, and moves first. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, UUID> createGame(@RequestBody CreateGameRequest request, Principal creator) {
        return Map.of("gameId", gameService.createGame(creator.getName(), request));
    }

    /** A game in progress. Only its two players can see it. */
    @GetMapping("/{gameId}")
    public GameStateResponse getGame(@PathVariable UUID gameId, Principal player) {
        return gameService.getGameState(gameId, player.getName());
    }

    /** A finished game, under the id it had while it was played. Only its two players can see it. */
    @GetMapping("/{gameId}/history")
    public GameHistoryResponse getGameHistory(@PathVariable UUID gameId, Principal player) {
        return gameService.getGameHistory(gameId, player.getName());
    }

    /** The requesting player's own hand. Not part of GameStateResponse, which goes to both players. */
    @GetMapping("/{gameId}/hand")
    public HandResponse getHand(@PathVariable UUID gameId, Principal player) {
        return gameService.getHand(gameId, player.getName());
    }

    @PostMapping("/{gameId}/moves")
    public GameStateResponse submitMove(@PathVariable UUID gameId,
                                        Principal player,
                                        @RequestBody MoveRequest move) {
        return gameService.submitMove(gameId, player.getName(), move);
    }

    @PostMapping("/{gameId}/pass")
    public GameStateResponse pass(@PathVariable UUID gameId, Principal player) {
        return gameService.pass(gameId, player.getName());
    }

    @PostMapping("/{gameId}/exchange")
    public GameStateResponse exchangeTiles(@PathVariable UUID gameId,
                                           Principal player,
                                           @RequestBody ExchangeRequest request) {
        return gameService.exchangeTiles(gameId, player.getName(), request);
    }
}
