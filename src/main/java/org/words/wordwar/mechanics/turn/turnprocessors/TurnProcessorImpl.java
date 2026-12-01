package org.words.wordwar.mechanics.turn.turnprocessors;

import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.board.FormedWord;
import org.words.wordwar.board.GameBoard;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.words.wordwar.mechanics.dictionary.Dictionary;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TurnResult;
import org.words.wordwar.mechanics.turn.scoring.ScoreCalculator;
import org.words.wordwar.player.Player;
import org.words.wordwar.tiles.LetterTile;

import java.util.ArrayList;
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
     * Committing or undoing the move is the caller's job (Game), which also owns the player's tiles.
     * A bad shape throws with the board unchanged; any later failure throws with the tiles still on the board.
     */
    @Override
    public TurnResult processTurn(GameBoard board, Submission submission) {
        if (submission == null) throw new InvalidMoveException("No tiles placed");

        // Checked before placing: once the tiles are down, the board is never empty
        boolean firstMove = board.isEmpty();

        // 1-2. Place the tiles and collect every word. Throws with the board unchanged if the shape is wrong
        List<FormedWord> words = board.placeMove(submission);
        List<BoardPosition> placed = submission.getPositions();

        // Which squares are new: used for the connection check and for bonuses
        Set<BoardPosition> newPlacements = new HashSet<>(placed);

        if (firstMove) {
            if (placed.size() < 2) throw new InvalidMoveException("The first move must use at least 2 tiles");
            // Only checked on the first move in case a move with the center letter is removed via REMOVE_WORD
            if (!newPlacements.contains(GameBoard.CENTER)) {
                throw new InvalidMoveException("The first move must cover the center square");
            }
        }
        // If all positions in every formed word are new, then the submission doesn't connect to any existing tile on the board
        else if (words.stream().allMatch(word -> newPlacements.containsAll(word.positions()))) {
            throw new InvalidMoveException("Tiles must connect to a word already on the board");
        }

        if (words.isEmpty()) throw new InvalidMoveException("A move must form a word of at least two letters");

        // 3.
        for (FormedWord word : words) {
            if (!validateWord(word.word())) throw new InvalidMoveException(word.word() + " is not a word");
        }

        // 4.
        int points = 0;
        for (FormedWord word : words) {
            points += scoreWord(board, word, newPlacements);
        }
        if (submission.getTiles().size() == ScoreCalculator.BINGO_LENGTH) {
            points += ScoreCalculator.BINGO_SCORE;
        }

        return new TurnResult(submission, words.stream().map(FormedWord::word).toList(), points);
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

    //! Needs to happen AFTER drawing replacement tiles
    public void swapHands(Player p1, Player p2) {
        List<LetterTile> tempHand =  new ArrayList<>(p1.getHand());
        p1.getHand().clear();
        p1.getHand().addAll(p2.getHand());
        p2.getHand().clear();
        p2.getHand().addAll(tempHand);
    }
}
