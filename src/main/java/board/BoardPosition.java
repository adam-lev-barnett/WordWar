package board;

import mechanics.pieceplacement.Direction;

/** A row/column coordinate on the game board. May point off the board; GameBoard checks bounds. */
public record BoardPosition(int row, int col) {

    /** The next square along a direction (right for horizontal, down for vertical). */
    public BoardPosition next(Direction direction) {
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
