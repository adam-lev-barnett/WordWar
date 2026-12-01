package org.words.wordwar.board;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.jspecify.annotations.NonNull;
import org.words.wordwar.mechanics.pieceplacement.Direction;

/** A row/column coordinate on the game board. May point off the board; GameBoard checks bounds. */
@Embeddable
public record BoardPosition(
        // ROW is a reserved word in H2, so the columns get explicit names
        @Column(name = "board_row")
        int row,
        @Column(name = "board_col")
        int col) {

    /** The next square along a direction (right for horizontal, down for vertical). */
    public BoardPosition getNext(Direction direction) {
        return direction == Direction.HORIZONTAL
                ? new BoardPosition(row, col + 1)
                : new BoardPosition(row + 1, col);
    }

    /** The previous square along a direction (left for horizontal, up for vertical). */
    public BoardPosition previous(Direction direction) {
        return direction == Direction.HORIZONTAL
                ? new BoardPosition(row, col - 1)
                : new BoardPosition(row - 1, col);
    }
}
