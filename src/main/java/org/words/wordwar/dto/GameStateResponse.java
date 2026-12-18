package org.words.wordwar.dto;

import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.board.BoardSquareEffect;
import org.words.wordwar.board.GameBoard;
import org.words.wordwar.game.Game;
import org.words.wordwar.game.GameEndReason;
import org.words.wordwar.mechanics.turn.LastTurn;
import org.words.wordwar.mechanics.turn.TurnType;
import org.words.wordwar.tiles.LetterTile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The game as the UI sees it. Returned by GET /api/games/{gameId} and pushed to /topic/games/{gameId}
 * after every move, pass, exchange and resignation. The last push for a game has status FINISHED; from then on the
 * game is only at GET /api/games/{gameId}/history.
 * The pushed state goes to both players, so hands don't belong here.
 *
 * @param board             every square, by row then column
 * @param currentPlayer     the name of the player whose turn it is, or null once the game is finished
 * @param tilesInBag        exchanging needs at least LetterBag.MAX_TILES of them
 * @param finalTurnsLeft    turns left before the game ends, or null while there are tiles in the bag
 * @param consecutivePasses Game.PASSES_TO_END of these end the game
 * @param lastTurn          what the last player did, or null before the first turn
 * @param winner            the winner's name, or null for a draw or a game in progress
 * @param endReason         why the game finished, or null while it's in progress
 */
public record GameStateResponse(
        UUID gameId,
        List<List<SquareView>> board,
        PlayerView player1,
        PlayerView player2,
        String currentPlayer,
        int tilesInBag,
        Integer finalTurnsLeft,
        int consecutivePasses,
        LastTurnView lastTurn,
        GameStatus status,
        String winner,
        GameEndReason endReason) {

    /**
     * One square: its effect, and the letter and points of the tile on it (null when empty).
     * A played blank shows its chosen letter and 0 points.
     */
    public record SquareView(BoardSquareEffect effect, Character letter, Integer points) {}

    /** tileCount is how many tiles are in the player's hand; which ones is only in their own HandResponse. */
    public record PlayerView(String name, int score, int tileCount) {}

    /** words, points and effects are empty or 0 unless type is MOVE. effects lists the special effects that fired. */
    public record LastTurnView(String player, TurnType type, List<String> words, int points,
                               List<BoardSquareEffect> effects) {}

    /** Reads the state out of a loaded game. Call it inside the transaction that loaded the game. */
    public static GameStateResponse buildResponse(Game game) {
        return new GameStateResponse(
                game.getId(),
                buildBoardView(game.getBoard()),
                new PlayerView(game.getP1().getName(), game.getP1Score(), game.getP1().getHand().size()),
                new PlayerView(game.getP2().getName(), game.getP2Score(), game.getP2().getHand().size()),
                game.isOver() ? null : game.getCurrentPlayer().getName(),
                game.getLetterBag().getTileCount(),
                game.getFinalTurnsLeft(),
                game.getConsecutivePasses(),
                buildLastTurnView(game.getLastTurn()),
                game.isOver() ? GameStatus.FINISHED : GameStatus.IN_PROGRESS,
                game.getWinner() == null ? null : game.getWinner().getName(),
                game.getEndReason());
    }

    private static LastTurnView buildLastTurnView(LastTurn lastTurn) {
        if (lastTurn == null) return null;
        // Copied, because JPA's own lists can't be read once the transaction is over
        return new LastTurnView(lastTurn.getPlayerName(), lastTurn.getType(), List.copyOf(lastTurn.getWords()),
                lastTurn.getPoints(), List.copyOf(lastTurn.getEffects()));
    }

    private static List<List<SquareView>> buildBoardView(GameBoard board) {
        List<List<SquareView>> rows = new ArrayList<>();
        for (int row = 0; row < GameBoard.SIZE; row++) {
            List<SquareView> squares = new ArrayList<>();
            for (int col = 0; col < GameBoard.SIZE; col++) {
                BoardPosition position = new BoardPosition(row, col);
                LetterTile tile = board.getTile(position);
                squares.add(new SquareView(board.getEffect(position),
                        tile == null ? null : tile.getLetter(),
                        tile == null ? null : tile.getPointValue()));
            }
            rows.add(squares);
        }
        return rows;
    }
}
