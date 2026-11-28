package org.words.wordwar.service;

import game.Game;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.words.wordwar.web.dto.CreateGameRequest;
import org.words.wordwar.web.dto.GameStateResponse;
import org.words.wordwar.web.dto.MoveRequest;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds the games in progress and connects requests to them.
 * Games are kept in memory for now (not in H2): Game, GameBoard and Player aren't JPA entities.
 */
@Service
public class GameService {

    // Requests for different games can arrive on different threads at the same time
    private final Map<String, Game> games = new ConcurrentHashMap<>();

    private final SimpMessagingTemplate messagingTemplate;

    public GameService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public String createGame(CreateGameRequest request) {
        String gameId = UUID.randomUUID().toString();
        // TODO: build the two Players from request.player1() and request.player2(), create the Game,
        //  and deal each player their starting tiles
        throw new UnsupportedOperationException("createGame isn't written yet");
    }

    public GameStateResponse getGameState(String gameId) {
        Game game = getGame(gameId);
        // TODO: fill in the rest of the state from the game
        return new GameStateResponse(gameId);
    }

    public GameStateResponse submitMove(String gameId, String playerName, MoveRequest move) {
        Game game = getGame(gameId);
        // TODO: find the player by name, and reject the move if it isn't their turn
        // TODO: build a Submission: each placement's rackIndex -> that player's LetterTile, at BoardPosition(row, col)
        // TODO: have the game process the turn (Game.submitMove)
        // TODO: build the new state and broadcast(gameId, state) so both players see the move
        throw new UnsupportedOperationException("submitMove isn't written yet");
    }

    private Game getGame(String gameId) {
        Game game = games.get(gameId);
        if (game == null) throw new GameNotFoundException(gameId);
        return game;
    }

    /** Pushes the game state to everyone subscribed to /topic/games/{gameId}. */
    private void broadcast(String gameId, GameStateResponse state) {
        messagingTemplate.convertAndSend("/topic/games/" + gameId, state);
    }
}
