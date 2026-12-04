package org.words.wordwar.mechanics.turn.scoring;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.board.FormedWord;
import org.words.wordwar.board.GameBoard;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TilePlacement;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.tiles.TileFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ScoreCalculator.scoreWord on its own. Words go down with GameBoard.placeMove, which skips the rules.
 * Point values: A, S, T = 1, C = 3, K = 5, blank = 0.
 * Squares used: (7,7) center = double word, (8,8) = double letter, (9,9) and (1,5) = triple letter. The rest are plain.
 */
public class ScoreCalculatorTest {

    private GameBoard board;

    @BeforeEach
    void setUp() {
        board = new GameBoard();
    }

    private static LetterTile tile(char letter) {
        try {
            return TileFactory.createLetterTile(letter);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static TilePlacement at(LetterTile tile, int row, int col) {
        return new TilePlacement(tile, new BoardPosition(row, col));
    }

    /** Places the tiles and returns the main word they form. */
    private FormedWord place(TilePlacement... placements) {
        return board.placeMove(new Submission(List.of(placements))).getFirst();
    }

    private static Set<BoardPosition> positionsOf(FormedWord word) {
        return new HashSet<>(word.positions());
    }

    private static int score(GameBoard board, FormedWord word, Set<BoardPosition> newPlacements) {
        return ScoreCalculator.INSTANCE.scoreWord(board, word, newPlacements);
    }

    @Test
    void plainSquares_sumFaceValues() {
        FormedWord cat = place(at(tile('C'), 3, 4), at(tile('A'), 3, 5), at(tile('T'), 3, 6));

        assertEquals(5, score(board, cat, positionsOf(cat))); // C3 + A1 + T1
    }

    @Test
    void doubleWord_newTile_doublesWord() {
        FormedWord cat = place(at(tile('C'), 7, 6), at(tile('A'), 7, 7), at(tile('T'), 7, 8));

        assertEquals(10, score(board, cat, positionsOf(cat))); // (C3 + A1 + T1) x 2
    }

    @Test
    void doubleLetter_newTile_doublesThatTile() {
        FormedWord cat = place(at(tile('C'), 8, 7), at(tile('A'), 8, 8), at(tile('T'), 8, 9));

        assertEquals(6, score(board, cat, positionsOf(cat))); // C3 + A1x2 + T1
    }

    @Test
    void tripleLetter_newTile_triplesThatTile() {
        FormedWord cat = place(at(tile('C'), 9, 7), at(tile('A'), 9, 8), at(tile('T'), 9, 9));

        assertEquals(7, score(board, cat, positionsOf(cat))); // C3 + A1 + T1x3
    }

    @Test
    void letterBonusAppliedBeforeWordBonus() {
        // Row 2: double word at (2,2), double letter at (2,6). placeMove skips the dictionary, so any letters work
        FormedWord word = place(at(tile('C'), 2, 2), at(tile('A'), 2, 3), at(tile('T'), 2, 4),
                at(tile('A'), 2, 5), at(tile('T'), 2, 6));

        // (C3 + A1 + T1 + A1 + T1x2) x 2 = 16. Doubling the word before the letter bonus would give 15
        assertEquals(16, score(board, word, positionsOf(word)));
    }

    @Test
    void multipleWordBonusesMultiply() {
        // Row 4: double words at (4,4) and (4,10), nothing else in between
        FormedWord word = place(at(tile('C'), 4, 4), at(tile('A'), 4, 5), at(tile('T'), 4, 6), at(tile('A'), 4, 7),
                at(tile('T'), 4, 8), at(tile('A'), 4, 9), at(tile('T'), 4, 10));

        // (C3 + 6 x 1) x 2 x 2 = 36
        assertEquals(36, score(board, word, positionsOf(word)));
    }

    @Test
    void existingTiles_getNoBonus() {
        FormedWord cat = place(at(tile('C'), 7, 6), at(tile('A'), 7, 7), at(tile('T'), 7, 8));

        // None of the tiles are new, so the center's double word doesn't apply
        assertEquals(5, score(board, cat, Set.of()));
    }

    @Test
    void blank_scoresZero() throws Exception {
        LetterTile blank = TileFactory.convertBlank(tile(TileFactory.BLANK), 'C');
        FormedWord cat = place(at(blank, 7, 6), at(tile('A'), 7, 7), at(tile('T'), 7, 8));

        assertEquals(4, score(board, cat, positionsOf(cat))); // (C0 + A1 + T1) x 2
    }

    @Test
    void score_bingo_applied_with_placing_max_tiles_in_hand() {
        // Row 1: triple letter at (1,5), the rest of cols 1-7 plain. All 7 tiles are new
        FormedWord attacks = place(at(tile('A'), 1, 1), at(tile('T'), 1, 2), at(tile('T'), 1, 3),
                at(tile('A'), 1, 4), at(tile('C'), 1, 5), at(tile('K'), 1, 6), at(tile('S'), 1, 7));

        Set<BoardPosition> newPlacements = positionsOf(attacks);
        int points = score(board, attacks, newPlacements) + ScoreCalculator.INSTANCE.getBingoBonus(newPlacements);

        // A1 + T1 + T1 + A1 + C3x3 + K5 + S1 = 19, + 50 bingo = 69
        assertEquals(19 + ScoreCalculator.BINGO_SCORE, points);
    }
}
