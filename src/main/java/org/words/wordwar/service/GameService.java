package org.words.wordwar.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.words.wordwar.game.Game;
import org.words.wordwar.repository.GameRepository;
import org.words.wordwar.web.dto.CreateGameRequest;
import org.words.wordwar.web.dto.GameStateResponse;
import org.words.wordwar.web.dto.MoveRequest;

import java.util.UUID;

/**
 * Connects requests to the games stored in the database.
 * Each method runs in one transaction: a game is loaded, changed and saved together.
 */
@Service
@Transactional
public class GameService {

    private final GameRepository gameRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public GameService(GameRepository gameRepository, SimpMessagingTemplate messagingTemplate) {
        this.gameRepository = gameRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public UUID createGame(CreateGameRequest request) {
        // TODO: build the two Players from request.player1() and request.player2(), create the Game,
        //  and deal each player their starting tiles. Save it with gameRepository.save(game) and return game.getId()
        throw new UnsupportedOperationException("createGame isn't written yet");
    }

    @Transactional(readOnly = true)
    public GameStateResponse getGameState(UUID gameId) {
        Game game = getGame(gameId);
        // TODO: fill in the rest of the state from the game
        return new GameStateResponse(gameId);
    }

    public GameStateResponse submitMove(UUID gameId, String playerName, MoveRequest move) {
        Game game = getGame(gameId);
        // TODO: find the player by name, and reject the move if it isn't their turn
        // TODO: build a Submission: each placement's rackIndex -> that player's LetterTile, at BoardPosition(row, col)
        // TODO: have the game process the turn (Game.submitMove)
        // TODO: build the new state and broadcast(gameId, state) so both players see the move
        throw new UnsupportedOperationException("submitMove isn't written yet");
    }

    private Game getGame(UUID gameId) {
        return gameRepository.findById(gameId).orElseThrow(() -> new GameNotFoundException(gameId));
    }

    /** Pushes the game state to everyone subscribed to /topic/games/{gameId}. */
    private void broadcast(UUID gameId, GameStateResponse state) {
        messagingTemplate.convertAndSend("/topic/games/" + gameId, state);
    }
}
