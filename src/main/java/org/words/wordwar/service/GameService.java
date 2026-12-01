package org.words.wordwar.service;

import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.exceptions.BadTurnException;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.words.wordwar.exceptions.InvalidTileException;
import org.words.wordwar.game.Game;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TilePlacement;
import org.words.wordwar.player.Player;
import org.words.wordwar.repository.GameRepository;
import org.words.wordwar.repository.UserRepository;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.tiles.TileFactory;
import org.words.wordwar.user.User;
import org.words.wordwar.web.dto.CreateGameRequest;
import org.words.wordwar.web.dto.GameStateResponse;
import org.words.wordwar.web.dto.MoveRequest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
    private static final Logger LOGGER = LoggerFactory.getLogger(GameService.class);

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
        return GameStateResponse.buildResponse(getGame(gameId));
    }

    public GameStateResponse submitMove(UUID gameId, String playerName, MoveRequest move) {
        Game game = getGame(gameId);

        if (playerName == null || playerName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing player name");
        }

        Player currentPlayer = game.getCurrentPlayer();
        if (currentPlayer == null) {
            LOGGER.warn("Game {} has no current player", gameId);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Current player not found");
        }
        if (!currentPlayer.getName().equals(playerName)) {
            throw new BadTurnException("Player " + playerName + " is not the same as current player: " + currentPlayer.getName());
        }

        // TODO: build a Submission: each placement's handIndex -> that player's LetterTile, at BoardPosition(row, col)
        Submission submission = buildSubmission(move, currentPlayer);
        game.submitMove(currentPlayer, submission);

        GameStateResponse response = GameStateResponse.buildResponse(getGame(gameId));
        broadcast(gameId, response);
        return response;
    }

    private static @NonNull Submission buildSubmission(MoveRequest move, Player currentPlayer) {
        List<TilePlacement> tilesToPlace = new ArrayList<>();
        List<LetterTile> hand = currentPlayer.getHand();
        Set<Integer> usedHandIndexes = new HashSet<>();

        for (MoveRequest.Placement placement : move.placements()) {
            int handIndex = placement.handIndex();
            if (handIndex < 0 || handIndex >= hand.size()) {
                throw new InvalidMoveException("No tile at hand position " + handIndex);
            }

            if (!usedHandIndexes.add(handIndex)) {
                throw new InvalidMoveException("The same tile was placed twice");
            }

            BoardPosition position = new BoardPosition(placement.row(),  placement.col());
            LetterTile tile = hand.get(handIndex);

            boolean isBlank = tile.getLetter() == TileFactory.BLANK;
            Character blankLetter = placement.blankLetter();
            if (isBlank && (blankLetter == null || !String.valueOf(blankLetter).matches("[A-Za-z]"))) {
                throw new InvalidMoveException("Choose a letter for the blank");
            }
            if (!isBlank && blankLetter != null) throw new InvalidMoveException("Only a blank can be given a letter");

            tilesToPlace.add(new TilePlacement(tile, position));
        }

        // Blanks get their letters only once every placement has been checked, so a rejected request
        // never leaves a blank with a letter. If the move itself is invalid, Game turns them back into blanks
        for (MoveRequest.Placement placement : move.placements()) {
            if (placement.blankLetter() == null) continue;
            try {
                TileFactory.convertBlank(hand.get(placement.handIndex()), placement.blankLetter());
            } catch (InvalidTileException e) {
                // Can't happen: the letter was checked above
                throw new IllegalStateException(e);
            }
        }

        return new Submission(tilesToPlace);
    }

    private Game getGame(UUID gameId) {
        return gameRepository.findById(gameId).orElseThrow(() -> new GameNotFoundException(gameId));
    }

    /** Pushes the game state to everyone subscribed to /topic/games/{gameId}. */
    private void broadcast(UUID gameId, GameStateResponse state) {
        messagingTemplate.convertAndSend("/topic/games/" + gameId, state);
    }
}
