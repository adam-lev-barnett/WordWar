package org.words.wordwar.dto;

import org.words.wordwar.dto.GameStateResponse.PlayerView;
import org.words.wordwar.game.GameHistory;

import java.util.List;
import java.util.UUID;

/**
 * GET /api/games/{gameId}/history: a finished game, for either of its players.
 *
 * @param winner the winner's username, or null for a draw
 * @param board  the final board's letters, one string per row; GameHistory.EMPTY_SQUARE marks an empty square
 */
public record GameHistoryResponse(
        UUID gameId,
        PlayerView player1,
        PlayerView player2,
        String winner,
        List<String> board) {

    /** Call it inside the transaction that loaded the history: the board rows load lazily. */
    public static GameHistoryResponse buildResponse(GameHistory history) {
        return new GameHistoryResponse(
                history.getGameId(),
                new PlayerView(history.getPlayer1Username(), history.getPlayer1Score()),
                new PlayerView(history.getPlayer2Username(), history.getPlayer2Score()),
                history.getWinnerUsername(),
                List.copyOf(history.getBoard()));
    }
}
