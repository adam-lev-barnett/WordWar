package org.words.wordwar.mechanics.turn.turnprocessors;

import org.words.wordwar.board.GameBoard;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TurnResult;

/** Interface for dynamic loading of rulesets per-game.
 * Each game gets a turn processing engine based on what kind of game they're playing.
 * Implementations hold no game state, so one instance can serve every game using that rule set. */
public interface TurnProcessor {
    boolean validateWord(String word);

    /**
     * Plays a submission on the board: validates the placement and every word it forms, then scores it.
     * Invalid moves throw InvalidMoveException with the reason to show the player. A valid move's tiles
     * stay on the board; the caller (Game) undoes an invalid one with GameBoard.undoMove.
     */
    TurnResult processTurn(GameBoard board, Submission submission);

}
