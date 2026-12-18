package org.words.wordwar.service;

import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.exceptions.BadTurnException;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.words.wordwar.exceptions.InvalidTileException;
import org.words.wordwar.game.Game;
import org.words.wordwar.game.GameHistory;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TilePlacement;
import org.words.wordwar.player.Player;
import org.words.wordwar.repository.GameHistoryRepository;
import org.words.wordwar.repository.GameRepository;
import org.words.wordwar.repository.UserRepository;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.tiles.TileFactory;
import org.words.wordwar.user.User;
import org.words.wordwar.dto.CreateGameRequest;
import org.words.wordwar.dto.ExchangeRequest;
import org.words.wordwar.dto.GameHistoryResponse;
import org.words.wordwar.dto.GameStateResponse;
import org.words.wordwar.dto.GameSummaryResponse;
import org.words.wordwar.dto.HandResponse;
import org.words.wordwar.dto.MoveRequest;

import java.util.ArrayList;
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
    private final ApplicationEventPublisher eventPublisher;
    private final UserRepository userRepository;
    private final GameHistoryRepository gameHistoryRepository;
    private static final Logger LOGGER = LoggerFactory.getLogger(GameService.class);

    public GameService(GameRepository gameRepository, ApplicationEventPublisher eventPublisher,
                       UserRepository userRepository, GameHistoryRepository gameHistoryRepository) {
        this.gameRepository = gameRepository;
        this.eventPublisher = eventPublisher;
        this.userRepository = userRepository;
        this.gameHistoryRepository = gameHistoryRepository;
    }

    /** The logged-in user creates the game against the opponent they name. The creator is player 1 and moves first. */
    public UUID createGame(String creatorName, CreateGameRequest request) {
        if (request.opponent() == null || request.opponent().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing opponent");
        }
        if (request.opponent().equals(creatorName)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can't play against yourself");
        }

        Player creator = new Player(findUser(creatorName));
        Player opponent = new Player(findUser(request.opponent()));
        Game newGame = new Game(creator, opponent);
        gameRepository.save(newGame);
        return newGame.getId();
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Could not find user with username " + username));
    }

    /** The player's games in progress, including ones an opponent started. */
    @Transactional(readOnly = true)
    public List<GameSummaryResponse> getActiveGames(String playerName) {
        return gameRepository.findAllByUser(findUser(playerName)).stream()
                .map(game -> GameSummaryResponse.buildResponse(game, playerName))
                .toList();
    }

    /** The player's finished games, most recent first. */
    @Transactional(readOnly = true)
    public List<GameHistoryResponse> getFinishedGames(String playerName) {
        return gameHistoryRepository.findAllByUsername(playerName).stream()
                .map(GameHistoryResponse::buildResponse)
                .toList();
    }

    /** A game in progress, for its two players only. */
    @Transactional(readOnly = true)
    public GameStateResponse getGameState(UUID gameId, String playerName) {
        Game game = getGame(gameId);
        getPlayer(game, playerName);
        return GameStateResponse.buildResponse(game);
    }

    /** A finished game, for its two players only. */
    @Transactional(readOnly = true)
    public GameHistoryResponse getGameHistory(UUID gameId, String playerName) {
        GameHistory history = gameHistoryRepository.findById(gameId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No finished game with id " + gameId));
        if (!history.hasPlayer(playerName)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, playerName + " was not a player in this game");
        }
        return GameHistoryResponse.buildResponse(history);
    }

    /** The requesting player's own hand. Either player can ask at any time, not only on their turn. */
    @Transactional(readOnly = true)
    public HandResponse getHand(UUID gameId, String playerName) {
        return HandResponse.buildResponse(getPlayer(getGame(gameId), playerName));
    }

    public GameStateResponse submitMove(UUID gameId, String playerName, MoveRequest move) {
        Game game = getGame(gameId);
        Player currentPlayer = getCurrentPlayer(game, playerName);

        Submission submission = buildSubmission(move, currentPlayer);
        game.submitMove(currentPlayer, submission);

        return completeAction(game);
    }

    public GameStateResponse pass(UUID gameId, String playerName) {
        Game game = getGame(gameId);
        Player currentPlayer = getCurrentPlayer(game, playerName);

        game.pass(currentPlayer);

        return completeAction(game);
    }

    /** The player gives up, on either player's turn, and the opponent wins. */
    public GameStateResponse resign(UUID gameId, String playerName) {
        Game game = getGame(gameId);
        game.resign(getPlayer(game, playerName));

        return completeAction(game);
    }

    public GameStateResponse exchangeTiles(UUID gameId, String playerName, ExchangeRequest request) {
        Game game = getGame(gameId);
        Player currentPlayer = getCurrentPlayer(game, playerName);

        // Each handIndex -> that player's own LetterTile. Game.exchangeTiles rejects an empty list
        // and the same tile chosen twice
        List<LetterTile> hand = currentPlayer.getHand();
        List<Integer> handIndexes = request.handIndexes() == null ? List.of() : request.handIndexes();
        List<LetterTile> tiles = new ArrayList<>();
        for (Integer handIndex : handIndexes) {
            if (handIndex == null || handIndex < 0 || handIndex >= hand.size()) {
                throw new InvalidMoveException("No tile at hand position " + handIndex);
            }
            tiles.add(hand.get(handIndex));
        }
        game.exchangeTiles(currentPlayer, tiles);

        return completeAction(game);
    }

    /**
     * Deleting a user: each game they're playing in ends at once, and the opponent wins.
     * Call before the user is deleted, while their players still exist.
     */
    public void forfeitAllGames(User user) {
        for (Game game : gameRepository.findAllByUser(user)) {
            Player leavingPlayer = game.getP1().getUser().getId().equals(user.getId()) ? game.getP1() : game.getP2();
            game.forfeit(leavingPlayer);
            completeAction(game);
        }
    }

    /**
     * After anything that changes a game: saves the result if that ended it, and sends the new state to both
     * players once everything is saved (GameBroadcaster).
     */
    private GameStateResponse completeAction(Game game) {
        // Built first: a finished game is about to be deleted
        GameStateResponse state = GameStateResponse.buildResponse(game);
        if (game.isOver()) saveResult(game);
        eventPublisher.publishEvent(new GameBroadcaster.GameChanged(state));
        return state;
    }

    /**
     * A game that has ended: the result goes into both users' GameRecords, the game is saved as a GameHistory,
     * then the live game is deleted along with its players.
     */
    private void saveResult(Game game) {
        Player winner = game.getWinner();
        if (winner == null) {
            game.getP1().getUser().getRecord().addDraw();
            game.getP2().getUser().getRecord().addDraw();
        } else {
            winner.getUser().getRecord().addWin();
            game.getOpponent(winner).getUser().getRecord().addLoss();
        }
        gameHistoryRepository.save(GameHistory.of(game));
        gameRepository.delete(game);
    }

    /** The player named in the request, as long as it's their turn. */
    private Player getCurrentPlayer(Game game, String playerName) {
        if (playerName == null || playerName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing player name");
        }

        Player currentPlayer = game.getCurrentPlayer();
        if (currentPlayer == null) {
            LOGGER.warn("Game {} has no current player", game.getId());
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Current player not found");
        }
        if (!currentPlayer.getName().equals(playerName)) {
            throw new BadTurnException("Player " + playerName + " is not the same as current player: " + currentPlayer.getName());
        }
        return currentPlayer;
    }

    /** The player named in the request, whoever's turn it is. */
    private Player getPlayer(Game game, String playerName) {
        if (playerName == null || playerName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing player name");
        }
        if (game.getP1().getName().equals(playerName)) return game.getP1();
        if (game.getP2().getName().equals(playerName)) return game.getP2();
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, playerName + " is not a player in this game");
    }

    private static @NonNull Submission buildSubmission(MoveRequest move, Player currentPlayer) {
        List<TilePlacement> tilesToPlace = new ArrayList<>();
        List<LetterTile> hand = currentPlayer.getHand();
        Set<Integer> usedHandIndexes = new HashSet<>();

        if (move.placements() == null || move.placements().contains(null)) throw new InvalidMoveException("No tiles placed");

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
}
