package mechanics.turn.turnprocessors;

import board.BoardPosition;
import board.FormedWord;
import board.GameBoard;
import exceptions.InvalidMoveException;
import mechanics.dictionary.Dictionary;
import mechanics.turn.Submission;
import mechanics.turn.TurnResult;
import mechanics.turn.scoring.ScoreCalculator;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Standard rules: dictionary words, standard bonus squares, 50-point bingo. */
public class TurnProcessorImpl implements TurnProcessor {

    @Override
    public boolean validateWord(String word) {
        return Dictionary.INSTANCE.validateWord(word);
    }

    /**
     * Runs one submitted move:
     *   1. Place the tiles and check the placement (one line, on empty squares, no empty gaps).
     *   2. Walk the placed tiles to collect every word: the main word plus each cross word.
     *   3. Check each word, stopping at the first one that isn't a word.
     *   4. Score each word, then add the bingo once for the move.
     * If anything fails, the placed tiles are removed so the board is left as it was.
     */
    @Override
    public TurnResult processTurn(GameBoard board, Submission submission) {
        if (submission == null) throw new InvalidMoveException("No tiles placed");

        // 1-2. Place the tiles and collect every word. Throws with the board unchanged if the shape is wrong
        List<FormedWord> words = board.placeMove(submission);
        List<BoardPosition> placed = submission.positions();

        try {
            // TODO: first move must cover the center (7,7); later moves must touch an existing tile

            if (words.isEmpty()) throw new InvalidMoveException("A move must form a word of at least two letters");

            // 3.
            for (FormedWord word : words) {
                if (!validateWord(word.word())) throw new InvalidMoveException(word.word() + " is not a word");
            }

            // 4. Built once per move: which squares are new and qualify for bonuses
            Set<BoardPosition> newPlacements = new HashSet<>(placed);
            int points = 0;
            for (FormedWord word : words) {
                points += scoreWord(board, word, newPlacements);
            }
            if (submission.tiles().size() == ScoreCalculator.BINGO_LENGTH) {
                points += ScoreCalculator.BINGO_SCORE;
            }

            return new TurnResult(submission, words.stream().map(FormedWord::word).toList(), points);
        } catch (RuntimeException e) {
            // Invalid words and any other failure: never leave this move's tiles behind
            board.removeTiles(placed);
            throw e;
        }
    }

    /**
     * Scores one word, walking its squares from first letter to last. Every letter counts at face value;
     * bonus squares apply only to tiles placed this turn. Bingo isn't included:
     * it's added once per move, not once per word.
     */
    private int scoreWord(GameBoard board, FormedWord word, Set<BoardPosition> newPlacements) {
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
}
