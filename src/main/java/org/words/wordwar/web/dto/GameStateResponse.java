package org.words.wordwar.web.dto;

import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.board.BoardSquareEffect;
import org.words.wordwar.board.GameBoard;
import org.words.wordwar.game.Game;
import org.words.wordwar.player.Player;
import org.words.wordwar.tiles.LetterTile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The game as the UI sees it. Returned by GET /api/games/{gameId} and pushed to /topic/games/{gameId}
 * after every successful move.
 * The pushed state goes to both players, so hands don't belong here.
 *
 * @param board         every square, by row then column
 * @param currentPlayer the name of the player whose turn it is
 */
public record GameStateResponse(
        UUID gameId,
        List<List<SquareView>> board,
        PlayerView player1,
        PlayerView player2,
        String currentPlayer) {

    /** One square: its effect, and the letter on it (null when empty). A played blank shows its chosen letter. */
    public record SquareView(BoardSquareEffect effect, Character letter) {}

    public record PlayerView(String name, int score) {}

    /** Reads the state out of a loaded game. Call it inside the transaction that loaded the game. */
    public static GameStateResponse from(Game game) {
        return new GameStateResponse(
                game.getId(),
                buildBoardView(game.getBoard()),
                new PlayerView(game.getP1().getName(), game.getP1Score()),
                new PlayerView(game.getP2().getName(), game.getP2Score()),
                game.getCurrentPlayer().getName());
    }

    private static List<List<SquareView>> buildBoardView(GameBoard board) {
        List<List<SquareView>> rows = new ArrayList<>();
        for (int row = 0; row < GameBoard.SIZE; row++) {
            List<SquareView> squares = new ArrayList<>();
            for (int col = 0; col < GameBoard.SIZE; col++) {
                BoardPosition position = new BoardPosition(row, col);
                LetterTile tile = board.getTile(position);
                squares.add(new SquareView(board.getEffect(position), tile == null ? null : tile.getLetter()));
            }
            rows.add(squares);
        }
        return rows;
    }
}
