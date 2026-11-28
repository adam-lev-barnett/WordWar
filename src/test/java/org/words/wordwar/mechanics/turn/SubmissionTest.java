package org.words.wordwar.mechanics.turn;

import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.words.wordwar.mechanics.pieceplacement.Direction;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TilePlacement;
import org.junit.jupiter.api.Test;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.tiles.TileFactory;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Submission.direction(): the shape checks that don't need the board. */
public class SubmissionTest {

    // ---------- Helpers ----------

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

    // ---------- direction() ----------

    @Test
    void direction_tilesInOneRow_horizontal() {
        // Out of board order on purpose: the order tiles were placed in doesn't matter
        Submission row = submission(at('T', 7, 8), at('C', 7, 6), at('A', 7, 7));

        assertEquals(Direction.HORIZONTAL, row.direction());
    }

    @Test
    void direction_tilesInOneColumn_vertical() {
        Submission column = submission(at('C', 6, 7), at('A', 7, 7), at('T', 8, 7));

        assertEquals(Direction.VERTICAL, column.direction());
    }

    @Test
    void direction_singleTile_horizontal() {
        assertEquals(Direction.HORIZONTAL, submission(at('A', 7, 7)).direction());
    }

    @Test
    void direction_tilesNotInOneLine_throws() {
        Submission diagonal = submission(at('C', 7, 7), at('A', 8, 8));

        assertThrows(InvalidMoveException.class, diagonal::direction);
    }

    @Test
    void direction_twoTilesOnSameSquare_throws() {
        Submission stacked = submission(at('C', 7, 7), at('A', 7, 7));

        assertThrows(InvalidMoveException.class, stacked::direction);
    }

    @Test
    void direction_noTiles_throws() {
        Submission empty = submission();

        assertThrows(InvalidMoveException.class, empty::direction);
    }
}
