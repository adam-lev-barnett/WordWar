package org.words.wordwar.board;


import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Transient;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.words.wordwar.mechanics.pieceplacement.Direction;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TilePlacement;
import org.words.wordwar.tiles.LetterTile;

import java.util.*;

import static org.words.wordwar.board.BoardSquareEffect.*;

/** Stored inside its Game. Only the placed tiles are saved; the layout is rebuilt from code. */
@Embeddable
public class GameBoard {

    // The squares: the fixed layout plus the placed tiles. Not stored (JPA can't map an array, and the layout
    // never changes). Built the first time it's needed, including after a game is loaded: see getSquares().
    @Transient
    private BoardSquare[][] gameBoard;

    // What's stored: every tile on the board with its square. placeMove/removeTiles keep it in step with the squares
    @ElementCollection
    @CollectionTable(name = "board_tiles")
    private List<TilePlacement> placedTiles = new ArrayList<>();

    /** Rows and columns on the board. */
    public static final int SIZE = 15;

    public static final BoardPosition CENTER = new BoardPosition(7, 7);

    /** The grid. Built from the layout and stored tiles the first time it's needed after a load. */
    private BoardSquare[][] getSquares() {
        if (gameBoard == null) gameBoard = rebuildSquares();
        return gameBoard;
    }

    /** Builds the grid: the fixed layout plus every stored tile. */
    private BoardSquare[][] rebuildSquares() {
        BoardSquare[][] squares = buildLayout();
        for (TilePlacement placement : placedTiles) {
            squares[placement.position().row()][placement.position().col()].setTile(placement.tile());
        }
        return squares;
    }

    // Hard-coded dimensions for now to mimic Scrabble board
    private static BoardSquare[][] buildLayout() {
        BoardSquare[][] gameBoard = new BoardSquare[15][15];

        gameBoard[0][0] = new BoardSquare(TRIPLE_WORD_SCORE);
        gameBoard[0][1] = new BoardSquare(PLAIN);
        gameBoard[0][2] = new BoardSquare(PLAIN);
        gameBoard[0][3] = new BoardSquare(PLAY_TWO);
        gameBoard[0][4] = new BoardSquare(PLAIN);
        gameBoard[0][5] = new BoardSquare(PLAIN);
        gameBoard[0][6] = new BoardSquare(PLAIN);
        gameBoard[0][7] = new BoardSquare(REMOVE_WORD);
        gameBoard[0][8] = new BoardSquare(PLAIN);
        gameBoard[0][9] = new BoardSquare(PLAIN);
        gameBoard[0][10] = new BoardSquare(PLAIN);
        gameBoard[0][11] = new BoardSquare(PLAY_TWO);
        gameBoard[0][12] = new BoardSquare(PLAIN);
        gameBoard[0][13] = new BoardSquare(PLAIN);
        gameBoard[0][14] = new BoardSquare(TRIPLE_WORD_SCORE);

        gameBoard[1][0] = new BoardSquare(PLAIN);
        gameBoard[1][1] = new BoardSquare(PLAIN);
        gameBoard[1][2] = new BoardSquare(PLAIN);
        gameBoard[1][3] = new BoardSquare(PLAIN);
        gameBoard[1][4] = new BoardSquare(PLAIN);
        gameBoard[1][5] = new BoardSquare(TRIPLE_LETTER_SCORE);
        gameBoard[1][6] = new BoardSquare(PLAIN);
        gameBoard[1][7] = new BoardSquare(PLAIN);
        gameBoard[1][8] = new BoardSquare(PLAIN);
        gameBoard[1][9] = new BoardSquare(TRIPLE_LETTER_SCORE);
        gameBoard[1][10] = new BoardSquare(PLAIN);
        gameBoard[1][11] = new BoardSquare(PLAIN);
        gameBoard[1][12] = new BoardSquare(PLAIN);
        gameBoard[1][13] = new BoardSquare(PLAIN);
        gameBoard[1][14] = new BoardSquare(PLAIN);

        gameBoard[2][0] = new BoardSquare(PLAIN);
        gameBoard[2][1] = new BoardSquare(PLAIN);
        gameBoard[2][2] = new BoardSquare(DOUBLE_WORD_SCORE);
        gameBoard[2][3] = new BoardSquare(PLAIN);
        gameBoard[2][4] = new BoardSquare(PLAIN);
        gameBoard[2][5] = new BoardSquare(PLAIN);
        gameBoard[2][6] = new BoardSquare(DOUBLE_LETTER_SCORE);
        gameBoard[2][7] = new BoardSquare(PLAIN);
        gameBoard[2][8] = new BoardSquare(DOUBLE_LETTER_SCORE);
        gameBoard[2][9] = new BoardSquare(PLAIN);
        gameBoard[2][10] = new BoardSquare(PLAIN);
        gameBoard[2][11] = new BoardSquare(PLAIN);
        gameBoard[2][12] = new BoardSquare(DOUBLE_WORD_SCORE);
        gameBoard[2][13] = new BoardSquare(PLAIN);
        gameBoard[2][14] = new BoardSquare(PLAIN);

        gameBoard[3][0] = new BoardSquare(PLAY_TWO);
        gameBoard[3][1] = new BoardSquare(PLAIN);
        gameBoard[3][2] = new BoardSquare(PLAIN);
        gameBoard[3][3] = new BoardSquare(HALVE_LETTERS);
        gameBoard[3][4] = new BoardSquare(PLAIN);
        gameBoard[3][5] = new BoardSquare(PLAIN);
        gameBoard[3][6] = new BoardSquare(PLAIN);
        gameBoard[3][7] = new BoardSquare(PLAY_TWO);
        gameBoard[3][8] = new BoardSquare(PLAIN);
        gameBoard[3][9] = new BoardSquare(PLAIN);
        gameBoard[3][10] = new BoardSquare(PLAIN);
        gameBoard[3][11] = new BoardSquare(HALVE_LETTERS);
        gameBoard[3][12] = new BoardSquare(PLAIN);
        gameBoard[3][13] = new BoardSquare(PLAIN);
        gameBoard[3][14] = new BoardSquare(PLAY_TWO);

        gameBoard[4][0] = new BoardSquare(PLAIN);
        gameBoard[4][1] = new BoardSquare(PLAIN);
        gameBoard[4][2] = new BoardSquare(PLAIN);
        gameBoard[4][3] = new BoardSquare(PLAIN);
        gameBoard[4][4] = new BoardSquare(DOUBLE_WORD_SCORE);
        gameBoard[4][5] = new BoardSquare(PLAIN);
        gameBoard[4][6] = new BoardSquare(PLAIN);
        gameBoard[4][7] = new BoardSquare(PLAIN);
        gameBoard[4][8] = new BoardSquare(PLAIN);
        gameBoard[4][9] = new BoardSquare(PLAIN);
        gameBoard[4][10] = new BoardSquare(DOUBLE_WORD_SCORE);
        gameBoard[4][11] = new BoardSquare(PLAIN);
        gameBoard[4][12] = new BoardSquare(PLAIN);
        gameBoard[4][13] = new BoardSquare(PLAIN);
        gameBoard[4][14] = new BoardSquare(PLAIN);

        gameBoard[5][0] = new BoardSquare(PLAIN);
        gameBoard[5][1] = new BoardSquare(TRIPLE_LETTER_SCORE);
        gameBoard[5][2] = new BoardSquare(PLAIN);
        gameBoard[5][3] = new BoardSquare(PLAIN);
        gameBoard[5][4] = new BoardSquare(PLAIN);
        gameBoard[5][5] = new BoardSquare(TRIPLE_LETTER_SCORE);
        gameBoard[5][6] = new BoardSquare(PLAIN);
        gameBoard[5][7] = new BoardSquare(PLAIN);
        gameBoard[5][8] = new BoardSquare(PLAIN);
        gameBoard[5][9] = new BoardSquare(TRIPLE_LETTER_SCORE);
        gameBoard[5][10] = new BoardSquare(PLAIN);
        gameBoard[5][11] = new BoardSquare(PLAIN);
        gameBoard[5][12] = new BoardSquare(PLAIN);
        gameBoard[5][13] = new BoardSquare(TRIPLE_LETTER_SCORE);
        gameBoard[5][14] = new BoardSquare(PLAIN);

        gameBoard[6][0] = new BoardSquare(PLAIN);
        gameBoard[6][1] = new BoardSquare(PLAIN);
        gameBoard[6][2] = new BoardSquare(DOUBLE_LETTER_SCORE);
        gameBoard[6][3] = new BoardSquare(PLAIN);
        gameBoard[6][4] = new BoardSquare(PLAIN);
        gameBoard[6][5] = new BoardSquare(PLAIN);
        gameBoard[6][6] = new BoardSquare(DOUBLE_LETTER_SCORE);
        gameBoard[6][7] = new BoardSquare(PLAIN);
        gameBoard[6][8] = new BoardSquare(DOUBLE_LETTER_SCORE);
        gameBoard[6][9] = new BoardSquare(PLAIN);
        gameBoard[6][10] = new BoardSquare(PLAIN);
        gameBoard[6][11] = new BoardSquare(PLAIN);
        gameBoard[6][12] = new BoardSquare(DOUBLE_LETTER_SCORE);
        gameBoard[6][13] = new BoardSquare(PLAIN);
        gameBoard[6][14] = new BoardSquare(PLAIN);

        gameBoard[7][0] = new BoardSquare(TILE_SWAP);
        gameBoard[7][1] = new BoardSquare(PLAIN);
        gameBoard[7][2] = new BoardSquare(PLAIN);
        gameBoard[7][3] = new BoardSquare(PLAY_TWO);
        gameBoard[7][4] = new BoardSquare(PLAIN);
        gameBoard[7][5] = new BoardSquare(PLAIN);
        gameBoard[7][6] = new BoardSquare(PLAIN);
        gameBoard[7][7] = new BoardSquare(DOUBLE_WORD_SCORE); // CENTER OF BOARD
        gameBoard[7][8] = new BoardSquare(PLAIN);
        gameBoard[7][9] = new BoardSquare(PLAIN);
        gameBoard[7][10] = new BoardSquare(PLAIN);
        gameBoard[7][11] = new BoardSquare(REMOVE_WORD);
        gameBoard[7][12] = new BoardSquare(PLAIN);
        gameBoard[7][13] = new BoardSquare(PLAIN);
        gameBoard[7][14] = new BoardSquare(TILE_SWAP);

        // Mirror top of board. Each square needs its own BoardSquare object: copying the row array
        // would share squares between mirrored rows, so a tile placed on row 8 would also appear on row 6.
        int j = 6;
        for (int i = 8; i < gameBoard.length && j >= 0; i++) {
            for (int k = 0; k < gameBoard[j].length; k++) {
                gameBoard[i][k] = new BoardSquare(gameBoard[j][k].getEffect());
            }
            j--;
        }

        return gameBoard;
    }


    // Test to make sure that the gameboard is constructed properly
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        for (BoardSquare[] bs : getSquares()) {
            sb.append(Arrays.toString(bs)).append("\n");
        }

        return sb.toString();
    }

    /**
     * Puts a submission's tiles on the board and returns every word they formed: the main word first
     * (unless it's a single letter), then the cross words.
     *
     * Throws InvalidMoveException, leaving the board as it was, unless:
     *   - all tiles are in one row or column and no two share a square (Submission.direction);
     *   - every tile is on the board, on an empty square;
     *   - there are no empty squares between them. Squares holding existing tiles are fine: the player
     *     plays around those letters (they still count in the word), never over them.
     */
    public List<FormedWord> placeMove(Submission submission) {
        Direction direction = submission.getDirection();
        List<BoardPosition> positions = submission.getPositions();
        for (BoardPosition position : positions) {
            if (!isOnBoard(position)) throw new InvalidMoveException("Tile placed off the board");
            if (getSquare(position).isFilled()) throw new InvalidMoveException("Square is already occupied");
        }

        for (TilePlacement placement : submission.placements()) {
            getSquare(placement.position()).setTile(placement.tile());
            placedTiles.add(placement);
        }

        try {
            // The walk only continues through filled squares, so if the line through the first tile
            // doesn't reach every placed tile, there's an empty square between them.
            FormedWord mainWord = walkWord(positions.getFirst(), direction);

            // convert to local hashset for easy lookups instead of n^2
            if (!new HashSet<>(mainWord.positions()).containsAll(positions)) {
                throw new InvalidMoveException("Tiles can't have empty squares between them");
            }

            return findCrossWords(mainWord, positions);
        } catch (RuntimeException e) {
            // Throws -> board unchanged
            removeTiles(positions);
            throw e;
        }
    }

    /**
     * Walks the board to find every word a move creates. The placed tiles must already be on the board.

     * 1. Main word: already walked by placeMove, along the move's direction.
     *    It also includes any tiles the user hasn't placed that form the full word
     *    (ex. "Creating the word 'talent' off of the last letter in 'built')

     * 2. Cross words: one walk per PLACED tile in the perpendicular direction
     *    (does not walk for every letter in the placed word, if any of the word uses already-placed
     *    tiles).The walk finds the words each tile completes with tiles already above/below it
     *    (horizontal move) or left/right of it (vertical move).

     * Point of direction detection: we only need to walk each placed tile in the perpendicular direction:
     * the main-direction walk is done once instead of once per tile.
     * Runs of a single letter aren't words, so they're skipped.
     */
    private List<FormedWord> findCrossWords(FormedWord mainWord, List<BoardPosition> placed) {
        List<FormedWord> words = new ArrayList<>();

        if (mainWord.getLength() > 1) words.add(mainWord);

        Direction crossDirection = mainWord.direction().getPerpendicular();
        for (BoardPosition position : placed) {
            FormedWord crossWord = walkWord(position, crossDirection);
            if (crossWord.getLength() > 1) words.add(crossWord);
        }

        return words;
    }

    /** Finds the full word running through a filled square in the given direction. */
    private FormedWord walkWord(BoardPosition position, Direction direction) {
        BoardPosition start = getStartOfWord(position, direction);
        BoardPosition end = getEndOfWord(position, direction);

        List<BoardPosition> positions = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        BoardPosition current = start;
        while (true) {
            positions.add(current);
            sb.append(getSquare(current).getTile().getLetter());
            if (current.equals(end)) break;
            current = current.getNext(direction);
        }

        return new FormedWord(sb.toString(), direction, positions);
    }

    /** Walks backward (left or up) from a filled square to the first letter of its word. */
    private BoardPosition getStartOfWord(BoardPosition position, Direction direction) {
        if (direction == null) throw new InvalidMoveException("Direction cannot be null");

        BoardPosition current = position;
        while (isFilled(current.previous(direction))) {
            current = current.previous(direction);
        }
        return current;
    }

    /** Walks forward (right or down) from a filled square to the last letter of its word. */
    private BoardPosition getEndOfWord(BoardPosition position, Direction direction) {
        if (direction == null) throw new InvalidMoveException("Direction cannot be null");

        BoardPosition current = position;
        while (isFilled(current.getNext(direction))) {
            current = current.getNext(direction);
        }
        return current;
    }

    /** Takes tiles back off the board, e.g. to roll back a move that turned out to be invalid. */
    public void removeTiles(List<BoardPosition> positions) {
        for (BoardPosition position : positions) {
            getSquare(position).setTile(null);
            placedTiles.removeIf(placement -> placement.position().equals(position));
        }
    }

    /** The tile on a square, or null if it's empty. */
    public LetterTile getTile(BoardPosition position) {
        return getSquare(position).getTile();
    }

    /** The square's bonus or special effect. */
    public BoardSquareEffect getEffect(BoardPosition position) {
        return getSquare(position).getEffect();
    }

    private BoardSquare getSquare(BoardPosition position) {
        return getSquares()[position.row()][position.col()];
    }

    private boolean isOnBoard(BoardPosition position) {
        BoardSquare[][] squares = getSquares();
        return position.row() >= 0 && position.row() < squares.length
                && position.col() >= 0 && position.col() < squares[position.row()].length;
    }

    private boolean isFilled(BoardPosition position) {
        return isOnBoard(position) && getSquare(position).isFilled();
    }

    /**
     * True when the board has no tiles, so the next move is a first move.
     * Doesn't look at the center: special effects can empty the center while other words are still on the board.
     */
    public boolean isEmpty() {
        return placedTiles.isEmpty();
    }

    /**
     * Takes a failed move's tiles back off the board. Only clears squares that hold this submission's own
     * tiles, so it's safe to call however far the move got: if a placement targeted an occupied square,
     * the tile already there stays, and positions off the board are skipped.
     */
    public void undoMove(Submission submission) {
        List<BoardPosition> ownTiles = new ArrayList<>();
        for (TilePlacement placement : submission.placements()) {
            BoardPosition position = placement.position();
            if (isOnBoard(position) && getTile(position) == placement.tile()) ownTiles.add(position);
        }
        removeTiles(ownTiles);
    }

    // Test gameBoard prints correctly
    public static void main(String[] args) {
        GameBoard gameBoardTest = new GameBoard();
        System.out.println(gameBoardTest);

    }

}
