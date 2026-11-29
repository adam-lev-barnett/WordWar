package org.words.wordwar.board;

import org.jspecify.annotations.NonNull;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.words.wordwar.mechanics.pieceplacement.Direction;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TilePlacement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.tiles.TileFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Board mechanics: placement shape, word walking, and board state. Rules and scoring are in TurnProcessorImplTest. */
public class GameBoardTest {

    private GameBoard board;
    private static final String WORD_PLACEMENTS_CSV =
            "src/test/java/org/words/wordwar/board/words-on-board-example.csv";

    @BeforeEach
    void setUp() {
        board = new GameBoard();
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
     * Plays four connected words onto the board, each through placeMove + commitMove like a real turn:

     *          col: 6  7  8  9  10
     *   row 7:      C  A  T
     *   row 8:      A  .  E
     *   row 9:      R  .  N  E  T

     * CAT is the first move, across the center. CAR runs down from its C, TEN runs down from its T,
     * and NET runs across from TEN's N. All four are in Dictionary's fallback test words,
     * and no two words touch anywhere else, so the board has no accidental extra words.
     */
    private void populateBoard() {
        board.placeMove(submission(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8)));
        board.commitMove();

        board.placeMove(submission(at('A', 8, 6), at('R', 9, 6)));
        board.commitMove();

        board.placeMove(submission(at('E', 8, 8), at('N', 9, 8)));
        board.commitMove();

        board.placeMove(submission(at('E', 9, 9), at('T', 9, 10)));
        board.commitMove();
    }

    /**
     * Loads tiles onto the board from a CSV laid out like the board: line r is row r and field c is column c,
     * both from 0 (see words-on-board-example.csv). Each non-empty cell is one letter; empty cells are empty squares.
     * Spreadsheet exports drop trailing empty rows and columns, so a file smaller than 15x15 is fine:
     * the missing cells are empty. The path is relative to the project root, where Maven runs the tests.

     * Each tile goes straight onto its square (a one-tile placeMove, which skips the rules),
     * then commitMove, so the board is no longer empty.
     */
    private void loadBoardWithWords() {
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(WORD_PLACEMENTS_CSV));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (lines.size() > 15) throw new IllegalArgumentException(WORD_PLACEMENTS_CSV + " has more than 15 rows");

        boolean placedAny = false;
        for (int row = 0; row < lines.size(); row++) {
            String[] cells = getCells(lines, row);

            for (int col = 0; col < cells.length; col++) {
                String cell = cells[col].trim();
                if (cell.isEmpty()) continue;
                if (cell.length() != 1) {
                    throw new IllegalArgumentException(
                            WORD_PLACEMENTS_CSV + " (" + row + "," + col + ") should be one letter, was \"" + cell + "\"");
                }
                board.placeMove(submission(at(cell.charAt(0), row, col)));
                placedAny = true;
            }
        }
        if (placedAny) board.commitMove();
    }

    private static String @NonNull [] getCells(List<String> lines, int row) {
        String line = lines.get(row);
        // Excel can start a CSV with a byte-order mark, which would otherwise read as a letter in (0,0)
        if (row == 0) line = line.replace("\uFEFF", "");

        // -1 keeps empty fields at the end of the line, so columns stay lined up
        String[] cells = line.split(",", -1);
        if (cells.length > 15) {
            throw new IllegalArgumentException(WORD_PLACEMENTS_CSV + " row " + row + " has more than 15 columns");
        }
        return cells;
    }

    // ---------- Board layout ----------

    @Test
    void constructor_mirroredRowsHaveSameEffects() {
        // Rows 8-14 mirror rows 6-0
        for (int row = 0; row <= 6; row++) {
            for (int col = 0; col < 15; col++) {
                assertEquals(board.getEffect(new BoardPosition(row, col)),
                        board.getEffect(new BoardPosition(14 - row, col)),
                        "row " + row + " and row " + (14 - row) + " differ at col " + col);
            }
        }
    }

    @Test
    void constructor_mirroredRowsAreSeparateSquares() {
        // A tile placed on row 8 must not appear on row 6
        board.placeMove(submission(at('A', 8, 3)));

        assertNotNull(board.getTile(new BoardPosition(8, 3)));
        assertNull(board.getTile(new BoardPosition(6, 3)));
    }

    // ---------- Placement shape (placeMove) ----------

    @Test
    void placeMove_horizontalTiles_returnsMainWord() {
        List<FormedWord> words = board.placeMove(submission(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8)));

        assertEquals(1, words.size());
        assertEquals("CAT", words.get(0).word());
        assertEquals(Direction.HORIZONTAL, words.get(0).direction());
        assertEquals(List.of(new BoardPosition(7, 6), new BoardPosition(7, 7), new BoardPosition(7, 8)),
                words.get(0).positions());
    }

    @Test
    void placeMove_verticalTiles_returnsMainWord() {
        List<FormedWord> words = board.placeMove(submission(at('C', 6, 7), at('A', 7, 7), at('T', 8, 7)));

        assertEquals(1, words.size());
        assertEquals("CAT", words.get(0).word());
        assertEquals(Direction.VERTICAL, words.get(0).direction());
    }

    @Test
    void placeMove_tilesNotInOneLine_throws() {
        assertThrows(InvalidMoveException.class,
                () -> board.placeMove(submission(at('C', 7, 7), at('A', 8, 8))));
    }

    @Test
    void placeMove_twoTilesOnSameSquare_throws() {
        assertThrows(InvalidMoveException.class,
                () -> board.placeMove(submission(at('C', 7, 7), at('A', 7, 7))));
    }

    @Test
    void placeMove_tileOffBoard_throws() {
        assertThrows(InvalidMoveException.class,
                () -> board.placeMove(submission(at('A', 7, 14), at('T', 7, 15))));
    }

    @Test
    void placeMove_squareAlreadyOccupied_throws() {
        populateBoard();

        // (7,7) holds CAT's A
        assertThrows(InvalidMoveException.class, () -> board.placeMove(submission(at('S', 7, 7))));
    }

    @Test
    void placeMove_emptySquareBetweenTiles_throwsAndLeavesBoardUnchanged() {
        // (7,7) is empty between C and T
        assertThrows(InvalidMoveException.class,
                () -> board.placeMove(submission(at('C', 7, 6), at('T', 7, 8))));

        assertNull(board.getTile(new BoardPosition(7, 6)));
        assertNull(board.getTile(new BoardPosition(7, 8)));
    }

    @Test
    void placeMove_existingTilesBetweenPlacedTiles_includesThemInWord() {
        board.placeMove(submission(at('A', 7, 7)));
        board.commitMove();

        // C and T are placed around the existing A
        List<FormedWord> words = board.placeMove(submission(at('C', 7, 6), at('T', 7, 8)));

        assertEquals("CAT", words.get(0).word());
        assertTrue(words.get(0).positions().contains(new BoardPosition(7, 7)));
    }

    // ---------- Word walking ----------

    @Test
    void placeMove_extendsExistingWord_mainWordIncludesExistingLetters() {
        board.placeMove(submission(at('A', 7, 7), at('T', 7, 8)));
        board.commitMove();

        List<FormedWord> words = board.placeMove(submission(at('C', 7, 6)));

        assertEquals(1, words.size());
        assertEquals("CAT", words.get(0).word());
    }

    @Test
    void placeMove_placedTilesTouchPerpendicularTiles_returnsEachCrossWord() {
        //   row 6:  A  T     (existing)
        //   row 7:  T  O     (placed)
        board.placeMove(submission(at('A', 6, 7), at('T', 6, 8)));
        board.commitMove();

        List<FormedWord> words = board.placeMove(submission(at('T', 7, 7), at('O', 7, 8)));

        // Main word, then one cross word per placed tile, in submission order
        assertEquals(List.of("TO", "AT", "TO"), words.stream().map(FormedWord::word).toList());
        assertEquals(Direction.VERTICAL, words.get(1).direction());
        assertEquals(Direction.VERTICAL, words.get(2).direction());
    }

    @Test
    void placeMove_mainWordIsFirst() {
        //   col:   6  7
        //   row 7: A  T     (A existing, T placed)
        //   row 8: T  O     (T existing, O placed)
        board.placeMove(submission(at('A', 7, 6), at('T', 8, 6)));
        board.commitMove();

        List<FormedWord> words = board.placeMove(submission(at('T', 7, 7), at('O', 8, 7)));

        assertEquals("TO", words.get(0).word());
        assertEquals(Direction.VERTICAL, words.get(0).direction());
        assertTrue(words.get(0).positions().containsAll(List.of(new BoardPosition(7, 7), new BoardPosition(8, 7))));
    }

    @Test
    void placeMove_singleTile_skipsOneLetterMainWord() {
        board.placeMove(submission(at('A', 7, 7), at('T', 7, 8)));
        board.commitMove();

        // O under the T: nothing beside it horizontally, so only the vertical word TO counts
        List<FormedWord> words = board.placeMove(submission(at('O', 8, 8)));

        assertEquals(1, words.size());
        assertEquals("TO", words.get(0).word());
        assertEquals(Direction.VERTICAL, words.get(0).direction());
    }

    @Test
    void placeMove_wordsRunToBoardEdge() {
        List<FormedWord> rightEdge = board.placeMove(submission(at('C', 0, 12), at('A', 0, 13), at('T', 0, 14)));
        List<FormedWord> bottomEdge = board.placeMove(submission(at('C', 12, 0), at('A', 13, 0), at('T', 14, 0)));

        assertEquals("CAT", rightEdge.get(0).word());
        assertEquals("CAT", bottomEdge.get(0).word());
    }

    // ---------- Board state ----------

    @Test
    void isEmpty_newBoard_true() {
        assertTrue(board.isEmpty());
    }

    @Test
    void isEmpty_afterPlaceMoveWithoutCommit_stillTrue() {
        board.placeMove(submission(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8)));

        assertTrue(board.isEmpty());
    }

    @Test
    void isEmpty_afterCommitMove_false() {
        board.placeMove(submission(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8)));
        board.commitMove();

        assertFalse(board.isEmpty());
    }

    @Test
    void removeTiles_clearsSquares() {
        Submission cat = submission(at('C', 7, 6), at('A', 7, 7), at('T', 7, 8));
        board.placeMove(cat);

        board.removeTiles(cat.positions());

        for (BoardPosition position : cat.positions()) {
            assertNull(board.getTile(position));
        }
        // The squares are free again
        assertDoesNotThrow(() -> board.placeMove(cat));
    }

}
