package org.words.wordwar.dto;

import org.words.wordwar.game.Game;
import org.words.wordwar.player.Player;

import java.util.UUID;

/** GET /api/games: one of the player's games in progress, as a row in their list of games. */
public record GameSummaryResponse(
        UUID gameId,
        String opponent,
        int yourScore,
        int opponentScore,
        boolean yourTurn) {

    public static GameSummaryResponse buildResponse(Game game, String username) {
        boolean isP1 = game.getP1().getName().equals(username);
        Player opponent = isP1 ? game.getP2() : game.getP1();
        return new GameSummaryResponse(
                game.getId(),
                opponent.getName(),
                isP1 ? game.getP1Score() : game.getP2Score(),
                isP1 ? game.getP2Score() : game.getP1Score(),
                game.getCurrentPlayer().getName().equals(username));
    }
}
