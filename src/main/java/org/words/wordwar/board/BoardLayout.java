package org.words.wordwar.board;

import static org.words.wordwar.board.BoardLayout.Key.*;

/**
 * The effect on every square of a board, written out as a grid so the code looks like the board.
 * Row 0 is the top, column 0 is the left. Each GameBoard stores which layout it was built from.
 *
 * To change a square, find it in the grid and change its code (see Key). Every layout is checked
 * to be 15x15 when the class loads, so a missing or extra square fails at startup.
 */
public enum BoardLayout {

    STANDARD(new BoardSquareEffect[][] {
        // 0   1   2   3   4   5   6   7   8   9   10  11  12  13  14
        { TW, __, __, P2, __, __, __, RW, __, __, __, P2, __, __, TW }, // 0
        { __, __, __, __, __, TL, __, __, __, TL, __, __, __, __, __ }, // 1
        { __, __, DW, __, __, __, DL, __, DL, __, __, __, DW, __, __ }, // 2
        { P2, __, __, HL, __, __, __, P2, __, __, __, HL, __, __, P2 }, // 3
        { __, __, __, __, DW, __, __, __, __, __, DW, __, __, __, __ }, // 4
        { __, TL, __, __, __, TL, __, __, __, TL, __, __, __, TL, __ }, // 5
        { __, __, DL, __, __, __, DL, __, DL, __, __, __, DL, __, __ }, // 6
        { SW, __, __, P2, __, __, __, DW, __, __, __, RW, __, __, SW }, // 7  (7,7) is the center
        { __, __, DL, __, __, __, DL, __, DL, __, __, __, DL, __, __ }, // 8
        { __, TL, __, __, __, TL, __, __, __, TL, __, __, __, TL, __ }, // 9
        { __, __, __, __, DW, __, __, __, __, __, DW, __, __, __, __ }, // 10
        { P2, __, __, HL, __, __, __, P2, __, __, __, HL, __, __, P2 }, // 11
        { __, __, DW, __, __, __, DL, __, DL, __, __, __, DW, __, __ }, // 12
        { __, __, __, __, __, TL, __, __, __, TL, __, __, __, __, __ }, // 13
        { NK, __, __, P2, __, __, __, RW, __, __, __, P2, __, __, TW }, // 14
    });

    private final BoardSquareEffect[][] grid;

    BoardLayout(BoardSquareEffect[][] grid) {
        if (grid.length != GameBoard.SIZE) {
            throw new IllegalArgumentException(name() + " has " + grid.length + " rows, needs " + GameBoard.SIZE);
        }
        for (int row = 0; row < grid.length; row++) {
            if (grid[row].length != GameBoard.SIZE) {
                throw new IllegalArgumentException(name() + " row " + row + " has " + grid[row].length
                        + " squares, needs " + GameBoard.SIZE);
            }
        }
        this.grid = grid;
    }

    public BoardSquareEffect getEffect(int row, int col) {
        return grid[row][col];
    }

    /**
     * Two-letter codes for the grids. They live in their own class because an enum's constants
     * can't use the enum's own static fields.
     */
    static final class Key {
        static final BoardSquareEffect __ = BoardSquareEffect.PLAIN;
        static final BoardSquareEffect DL = BoardSquareEffect.DOUBLE_LETTER_SCORE;
        static final BoardSquareEffect TL = BoardSquareEffect.TRIPLE_LETTER_SCORE;
        static final BoardSquareEffect DW = BoardSquareEffect.DOUBLE_WORD_SCORE;
        static final BoardSquareEffect TW = BoardSquareEffect.TRIPLE_WORD_SCORE;
        static final BoardSquareEffect SW = BoardSquareEffect.TILE_SWAP;
        static final BoardSquareEffect RW = BoardSquareEffect.REMOVE_WORD;
        static final BoardSquareEffect HL = BoardSquareEffect.HALVE_LETTERS;
        static final BoardSquareEffect P2 = BoardSquareEffect.PLAY_TWO;
        static final BoardSquareEffect NK = BoardSquareEffect.NUKE;

        private Key() {}
    }
}
