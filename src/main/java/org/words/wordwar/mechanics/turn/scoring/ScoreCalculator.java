package org.words.wordwar.mechanics.turn.scoring;

import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.board.BoardSquareEffect;
import org.words.wordwar.board.FormedWord;
import org.words.wordwar.board.GameBoard;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.tiles.LetterTile;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public enum ScoreCalculator {
    INSTANCE;
    public static final int BINGO_LENGTH = 7;
    public static final int BINGO_SCORE = 50;

    /**
     * Scores one word, walking its squares from first letter to last. Every letter counts at face value;
     * bonus squares apply only to tiles placed this turn. Bingo isn't included:
     * it's added once per move, not once per word.
     */
    public int scoreWord(GameBoard board, FormedWord word, Set<BoardPosition> newPlacements) {
        int score = 0;

        // Chance of multiple word multipliers. Multiplied by the appropriate factor after letter scoring
        int multiplier = 1;

        for (BoardPosition current : word.positions()) {
            // New and existing tiles are both on the board by now, so read every tile from its square
            int letterValue = board.getTile(current).getPointValue();

            // Only tiles placed this turn get the square's bonus
            if (newPlacements.contains(current)) {
                switch (board.getEffect(current)) {
                    case DOUBLE_LETTER_SCORE -> letterValue *= 2;
                    case TRIPLE_LETTER_SCORE -> letterValue *= 3;
                    case DOUBLE_WORD_SCORE -> multiplier *= 2;
                    case TRIPLE_WORD_SCORE -> multiplier *= 3;
                    default -> { }
                }
            }
            score += letterValue;
        }

        return score * multiplier;
    }

    /** The bingo bonus for a whole move: added once per move, not once per word. */
    public int getBingoBonus(Set<BoardPosition> newPlacements) {
        return newPlacements.size() >= BINGO_LENGTH ? BINGO_SCORE : 0;
    }

    //TODO
    public boolean validateBingo(Submission submission) {
        return false;
    }

}
