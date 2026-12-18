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

        // Which squares are new; used to ensure words are connected and to hold bonuses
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

        // 4. Scores all tiles, effects, and adds bingo bonus if applicable
        int points = 0;
        for (FormedWord word : words) {
            points += ScoreCalculator.INSTANCE.scoreWord(board, word, newPlacements);
        }
        points += ScoreCalculator.INSTANCE.getBingoBonus(newPlacements);

        return new TurnResult(submission, words.stream().map(FormedWord::word).toList(), points);
    }

    public TurnResult processTurn(GameBoard board, Submission submission1, Submission submission2) throws Exception {
        if (submission1 == null && submission2 == null) throw new InvalidMoveException("No tiles placed");

        // If no second move submitted, process as normal
        if (submission1 != null && submission2 == null) processTurn(board, submission1);

        //TODO finish method for playing two words
        throw new Exception("Method incomplete");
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
