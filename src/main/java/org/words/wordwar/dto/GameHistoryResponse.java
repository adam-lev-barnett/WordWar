package org.words.wordwar.dto;

import org.words.wordwar.game.GameEndReason;
import org.words.wordwar.game.GameHistory;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * GET /api/games/{gameId}/history: a finished game, for either of its players.
 * GET /api/games/history: all of the player's finished games.
 *
 * @param winner the winner's username, or null for a draw
 * @param board  the final board's letters, one string per row; GameHistory.EMPTY_SQUARE marks an empty square
 */
public record GameHistoryResponse(
        UUID gameId,
        PlayerResult player1,
        PlayerResult player2,
        String winner,
        GameEndReason endReason,
        Instant finishedAt,
        List<String> board) {

    public record PlayerResult(String name, int score) {}

    /** Call it inside the transaction that loaded the history: the board rows load lazily. */
    public static GameHistoryResponse buildResponse(GameHistory history) {
        return new GameHistoryResponse(
                history.getGameId(),
                new PlayerResult(history.getPlayer1Username(), history.getPlayer1Score()),
                new PlayerResult(history.getPlayer2Username(), history.getPlayer2Score()),
                history.getWinnerUsername(),
                history.getEndReason(),
                history.getFinishedAt(),
                List.copyOf(history.getBoard()));
    }
}
