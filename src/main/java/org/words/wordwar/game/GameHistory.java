package org.words.wordwar.game;

import jakarta.persistence.*;
import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.board.GameBoard;
import org.words.wordwar.player.Player;
import org.words.wordwar.tiles.LetterTile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What's kept of a game after it ends: the usernames, the final scores, the winner and the final board.
 * The live Game is deleted once this is saved. Usernames are plain text, not links to User,
 * so deleting a user never touches the history of their games.
 */
@Entity
public class GameHistory {

    /** Marks an empty square in a board row. */
    public static final char EMPTY_SQUARE = '.';

    // The finished game's own id, so it's found by the same id the game had while it was played
    @Id
    private UUID gameId;

    private String player1Username;
    private String player2Username;
    private int player1Score;
    private int player2Score;

    // Stored rather than worked out from the scores: a player who wins because the other player's
    // user was deleted can be behind on points. Null for a draw
    private String winnerUsername;

    @Enumerated(EnumType.STRING)
    private GameEndReason endReason;

    private Instant finishedAt;

    // The final board's letters, one string of GameBoard.SIZE characters per row, top to bottom.
    // A played blank shows the letter it stood for
    @ElementCollection
    @CollectionTable(name = "game_history_board")
    @OrderColumn
    private List<String> board = new ArrayList<>();

    // For JPA
    protected GameHistory() {}

    /** The record of a game that has just ended. */
    public static GameHistory of(Game game) {
        Player winner = game.getWinner();
        GameHistory history = new GameHistory();
        history.gameId = game.getId();
        history.player1Username = game.getP1().getName();
        history.player2Username = game.getP2().getName();
        history.player1Score = game.getP1Score();
        history.player2Score = game.getP2Score();
        history.winnerUsername = winner == null ? null : winner.getName();
        history.endReason = game.getEndReason();
        history.finishedAt = Instant.now();
        history.board = buildBoardRows(game.getBoard());
        return history;
    }

    private static List<String> buildBoardRows(GameBoard board) {
        List<String> rows = new ArrayList<>();
        for (int row = 0; row < GameBoard.SIZE; row++) {
            StringBuilder letters = new StringBuilder();
            for (int col = 0; col < GameBoard.SIZE; col++) {
                LetterTile tile = board.getTile(new BoardPosition(row, col));
                letters.append(tile == null ? EMPTY_SQUARE : tile.getLetter());
            }
            rows.add(letters.toString());
        }
        return rows;
    }

    public UUID getGameId() {
        return gameId;
    }

    /** Whether the username was one of the game's two players. */
    public boolean hasPlayer(String username) {
        return username.equals(player1Username) || username.equals(player2Username);
    }

    public String getPlayer1Username() {
        return player1Username;
    }

    public String getPlayer2Username() {
        return player2Username;
    }

    public int getPlayer1Score() {
        return player1Score;
    }

    public int getPlayer2Score() {
        return player2Score;
    }

    public String getWinnerUsername() {
        return winnerUsername;
    }

    public GameEndReason getEndReason() {
        return endReason;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public List<String> getBoard() {
        return board;
    }
}
