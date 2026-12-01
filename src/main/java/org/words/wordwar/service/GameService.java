package org.words.wordwar.service;

import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.words.wordwar.game.Game;
import org.words.wordwar.player.Player;
import org.words.wordwar.repository.GameRepository;
import org.words.wordwar.repository.UserRepository;
import org.words.wordwar.user.User;
import org.words.wordwar.web.dto.CreateGameRequest;
import org.words.wordwar.web.dto.GameStateResponse;
import org.words.wordwar.web.dto.MoveRequest;

import java.util.Arrays;
import java.util.List;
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
    private final UserRepository userRepository;

    public GameService(GameRepository gameRepository, SimpMessagingTemplate messagingTemplate, UserRepository userRepository) {
        this.gameRepository = gameRepository;
        this.messagingTemplate = messagingTemplate;
        this.userRepository = userRepository;
    }

    public UUID createGame(CreateGameRequest request) {
        List<Player> players = createPlayersFromUsers(request);
        Game newGame = new Game(players.getFirst(), players.getLast());
        gameRepository.save(newGame);
        return newGame.getId();
    }

    /** Validates UserRepository contains users with the given usernames and converts them to Player objects for game creation*/
    private List<Player> createPlayersFromUsers(CreateGameRequest request) {
        User user1 = userRepository
                .findByUsername(request.player1())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Could not find user with username " + request.player1()));

        User user2 = userRepository
                .findByUsername(request.player2())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Could not find user with username " + request.player2()));

        Player p1 = new Player(user1);
        Player p2 = new Player(user2);

        return Arrays.asList(p1, p2);
    }

    @Transactional(readOnly = true)
    public GameStateResponse getGameState(UUID gameId) {
        return GameStateResponse.from(getGame(gameId));
    }

    public GameStateResponse submitMove(UUID gameId, String playerName, MoveRequest move) {
        Game game = getGame(gameId);
        // TODO: find the player by name, and reject the move if it isn't their turn
        // TODO: build a Submission: each placement's handIndex -> that player's LetterTile, at BoardPosition(row, col)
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
