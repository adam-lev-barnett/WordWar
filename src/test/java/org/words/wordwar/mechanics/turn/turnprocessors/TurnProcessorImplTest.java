package org.words.wordwar.mechanics.turn.turnprocessors;

import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.board.GameBoard;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TilePlacement;
import org.words.wordwar.mechanics.turn.TurnResult;
import org.words.wordwar.mechanics.turn.turnprocessors.TurnProcessor;
import org.words.wordwar.mechanics.turn.turnprocessors.TurnProcessorImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.tiles.TileFactory;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Standard rules: placement rules, dictionary checks, rollback, and scoring.
 * While wordList.txt is empty, Dictionary uses its fallback test words (CAT, AT, STAR, ...).
 *
 * Point values: A, E, N, O, T = 1, C = 3, H = 4.
 * Squares used below: (7,7) center = double word, (8,8) = double letter, (9,9) = triple letter,
 * (10,10) and (0,0) = double/triple word. Everything else used is plain.
 */
public class TurnProcessorImplTest {

    private GameBoard board;
    private TurnProcessor processor;

    @BeforeEach
    void setUp() {
        board = new GameBoard();
        processor = new TurnProcessorImpl();
    }

    // ---------- Helpers ----------

    /** A real tile from TileFactory, so point values match the game. */
    private static LetterTile tile(char letter) {
        try {
            return TileFactory.createLetterTile(letter);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static TilePlacement at(char letter, int row, int col) {
        return new TilePlacement(tile(letter), new BoardPosition(row, col));
    }

    private static Submission submission(TilePlacement... placements) {
        return new Submission(List.of(placements));
    }

    /**
     * Plays a move the way Game.submitMove does: the processor runs the turn, and the move is undone
     * if the processor throws. (Undoing is Game's job, not the processor's.)
     */
    private TurnResult play(TilePlacement... placements) {
        Submission submission = submission(placements);
        try {
            return processor.processTurn(board, submission);
        } catch (RuntimeException e) {
            board.undoMove(submission);
            throw e;
        }
    }

    /** Puts existing tiles straight onto the board, skipping the rules, to set up a position. */
    private void setUpBoard(TilePlacement... placements) {
        board.placeMove(submission(placements));
    }

    // ---------- First move ----------

    @Test
    void firstMove_coversCenter_valid() {
        TurnResult result = play(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8));

        assertEquals(List.of("CAT"), result.words());
        assertFalse(board.isEmpty());
        assertNotNull(board.getTile(GameBoard.CENTER));
    }

    @Test
    void firstMove_missesCenter_throws() {
        assertThrows(InvalidMoveException.class, () -> play(at('C', 6, 6), at('A', 6, 7), at('T', 6, 8)));
    }

    @Test
    void firstMove_singleTile_throws() {
        assertThrows(InvalidMoveException.class, () -> play(at('A', 7, 7)));
    }

    @Test
    void firstMove_invalid_boardStaysEmpty() {
        // A rolled-back first move takes its tiles back off, so isEmpty() is still true
        assertThrows(InvalidMoveException.class, () -> play(at('C', 6, 6), at('A', 6, 7), at('T', 6, 8)));

        assertTrue(board.isEmpty());
        assertNull(board.getTile(new BoardPosition(6, 7)));

        // The next move is still a first move
        assertDoesNotThrow(() -> play(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8)));
    }

    // ---------- Later moves ----------

    @Test
    void laterMove_connectedToExistingWord_valid() {
        play(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8));

        // ANT down from CAT's A
        TurnResult result = play(at('N', 8, 7), at('T', 9, 7));

        assertEquals(List.of("ANT"), result.words());
    }

    @Test
    void laterMove_notConnected_throws() {
        play(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8));

        assertThrows(InvalidMoveException.class, () -> play(at('A', 2, 2), at('T', 2, 3)));
    }

    @Test
    void laterMove_coversEmptyCenter_isNotAFirstMove() {
        // Once the board has tiles, covering the center doesn't make it a first move
        play(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8));
        // Stands in for a special effect emptying the center: C _ T
        board.removeTiles(List.of(GameBoard.CENTER));

        // One tile is fine here (a first move would need 2), and the center is just a double word
        TurnResult result = play(at('A', 7, 7));

        assertEquals(List.of("CAT"), result.words());
        assertEquals(10, result.points()); // (C3 + A1 + T1) x 2
    }

    // ---------- Dictionary and rollback ----------

    @Test
    void invalidMainWord_throwsAndRollsBack() {
        assertThrows(InvalidMoveException.class, () -> play(at('T', 7, 6), at('A', 7, 7), at('C', 7, 8)));

        assertNull(board.getTile(new BoardPosition(7, 6)));
        assertNull(board.getTile(new BoardPosition(7, 7)));
        assertNull(board.getTile(new BoardPosition(7, 8)));
        assertTrue(board.isEmpty());
    }

    @Test
    void invalidCrossWord_throwsAndRollsBack() {
        play(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8));

        // Main word AT is fine, and so is the cross word AT under CAT's A, but CA under the C isn't a word
        assertThrows(InvalidMoveException.class, () -> play(at('A', 8, 6), at('T', 8, 7)));

        assertNull(board.getTile(new BoardPosition(8, 6)));
        assertNull(board.getTile(new BoardPosition(8, 7)));
        // CAT is untouched
        assertNotNull(board.getTile(new BoardPosition(7, 6)));
    }

    @Test
    void nullSubmission_throws() {
        assertThrows(InvalidMoveException.class, () -> processor.processTurn(board, null));
    }

    @Test
    void validMove_returnsEveryWordFormed() {
        //   row 7:  A  T     (first move)
        //   row 8:  T  O     (this move)
        play(at('A', 7, 7), at('T', 7, 8));

        TurnResult result = play(at('T', 8, 7), at('O', 8, 8));

        assertEquals(List.of("TO", "AT", "TO"), result.words());
    }

    // ---------- Scoring ----------

    @Test
    void score_plainSquares_sumsFaceValues() {
        // AT on plain squares (3,5)-(3,6), then H on plain (3,4) makes HAT
        setUpBoard(at('A', 3, 5), at('T', 3, 6));

        TurnResult result = play(at('H', 3, 4));

        assertEquals(6, result.points()); // H4 + A1 + T1
    }

    @Test
    void score_doubleLetter_doublesThatTile() {
        play(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8));

        // TEN down from CAT's T. E lands on the double letter at (8,8)
        TurnResult result = play(at('E', 8, 8), at('N', 9, 8));

        assertEquals(4, result.points()); // T1 + E1x2 + N1
    }

    @Test
    void score_tripleLetter_triplesThatTile() {
        play(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8));
        play(at('E', 8, 8), at('N', 9, 8));

        // NET across from TEN's N. E lands on the triple letter at (9,9)
        TurnResult result = play(at('E', 9, 9), at('T', 9, 10));

        assertEquals(5, result.points()); // N1 + E1x3 + T1
    }

    @Test
    void score_doubleWord_doublesWholeWord() {
        // The center is a double word
        TurnResult result = play(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8));

        assertEquals(10, result.points()); // (C3 + A1 + T1) x 2
    }

    @Test
    void score_tripleWord_triplesWholeWord() {
        // AT along the top edge, then C on the triple word corner (0,0) makes CAT
        setUpBoard(at('A', 0, 1), at('T', 0, 2));

        TurnResult result = play(at('C', 0, 0));

        assertEquals(15, result.points()); // (C3 + A1 + T1) x 3
    }

    @Test
    void score_letterBonusAppliedBeforeWordBonus() {
        // TRAIN across row 2 around an existing R: T is on the double word at (2,2), N on the double letter at (2,6)
        setUpBoard(at('R', 2, 3));

        TurnResult result = play(at('T', 2, 2), at('A', 2, 4), at('I', 2, 5), at('N', 2, 6));

        assertEquals(12, result.points()); // (T1 + R1 + A1 + I1 + N1x2) x 2
    }

    @Test
    void score_multipleWordBonusesMultiply() {
        // TRAINED across row 4 around an existing I: T and D are on the double words at (4,4) and (4,10)
        setUpBoard(at('I', 4, 7));

        TurnResult result = play(at('T', 4, 4), at('R', 4, 5), at('A', 4, 6),
                at('N', 4, 8), at('E', 4, 9), at('D', 4, 10));

        assertEquals(32, result.points()); // (6 x 1 point + D2) x 2 x 2
    }

    @Test
    void score_existingTilesCountFaceValueWithoutBonus() {
        // CAT's A sits on the center double word
        play(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8));

        // ANT down from that A, on plain squares. The A's double word was used up by CAT
        TurnResult result = play(at('N', 8, 7), at('T', 9, 7));

        assertEquals(3, result.points()); // A1 + N1 + T1, not doubled
    }

    @Test
    void score_crossWordsScoredSeparately() {
        //   row 7:  A  T     (first move)
        //   row 8:  T  O     (this move; O is on the double letter at (8,8))
        play(at('A', 7, 7), at('T', 7, 8));

        TurnResult result = play(at('T', 8, 7), at('O', 8, 8));

        // TO = T1 + O1x2 = 3, AT = A1 + T1 = 2, TO = T1 + O1x2 = 3
        assertEquals(8, result.points());
    }

    @Test
    void score_wordBonusAtCrossingAppliesToBothWords() {
        //   col:     10 11
        //   row 9:   A        (existing)
        //   row 10:  T  O     (this move; T is on the double word at (10,10))
        setUpBoard(at('A', 9, 10));

        TurnResult result = play(at('T', 10, 10), at('O', 10, 11));

        assertEquals(List.of("TO", "AT"), result.words());
        // TO = (T1 + O1) x 2 = 4, AT = (A1 + T1) x 2 = 4
        assertEquals(8, result.points());
    }

    @Test
    void score_bingo_addsFiftyOncePerMove() {
        // All 7 tiles in one move, ending on the center double word
        TurnResult result = play(at('T', 7, 1), at('R', 7, 2), at('A', 7, 3), at('I', 7, 4),
                at('N', 7, 5), at('E', 7, 6), at('D', 7, 7));

        assertEquals(66, result.points()); // (6 x 1 point + D2) x 2 + 50. The bonus isn't doubled
    }
}
