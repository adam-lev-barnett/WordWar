package board;


import exceptions.InvalidMoveException;
import mechanics.dictionary.Dictionary;
import mechanics.pieceplacement.Direction;
import mechanics.turn.Submission;
import mechanics.turn.TilePlacement;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static board.BoardSquareEffect.*;

// Hard-coded dimensions for now to mimic Scrabble board
public class GameBoard {

    private final BoardSquare[][] gameBoard = new BoardSquare[15][15];

    public GameBoard() {
        gameBoard[0][0] = new BoardSquare(TRIPLE_WORD_SCORE);
        gameBoard[0][1] = new BoardSquare(PLAIN);
        gameBoard[0][2] = new BoardSquare(PLAIN);
        gameBoard[0][3] = new BoardSquare(TILE_SWAP);
        gameBoard[0][4] = new BoardSquare(PLAIN);
        gameBoard[0][5] = new BoardSquare(PLAIN);
        gameBoard[0][6] = new BoardSquare(PLAIN);
        gameBoard[0][7] = new BoardSquare(REMOVE_WORD);
        gameBoard[0][8] = new BoardSquare(PLAIN);
        gameBoard[0][9] = new BoardSquare(PLAIN);
        gameBoard[0][10] = new BoardSquare(PLAIN);
        gameBoard[0][11] = new BoardSquare(TILE_SWAP);
        gameBoard[0][12] = new BoardSquare(PLAIN);
        gameBoard[0][13] = new BoardSquare(PLAIN);
        gameBoard[0][14] = new BoardSquare(TRIPLE_WORD_SCORE);

        gameBoard[1][0] = new BoardSquare(PLAIN);
        gameBoard[1][1] = new BoardSquare(DOUBLE_WORD_SCORE);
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
        gameBoard[1][13] = new BoardSquare(DOUBLE_WORD_SCORE);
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

        gameBoard[3][0] = new BoardSquare(TILE_SWAP);
        gameBoard[3][1] = new BoardSquare(PLAIN);
        gameBoard[3][2] = new BoardSquare(PLAIN);
        gameBoard[3][3] = new BoardSquare(HALVE_LETTERS);
        gameBoard[3][4] = new BoardSquare(PLAIN);
        gameBoard[3][5] = new BoardSquare(PLAIN);
        gameBoard[3][6] = new BoardSquare(PLAIN);
        gameBoard[3][7] = new BoardSquare(TILE_SWAP);
        gameBoard[3][8] = new BoardSquare(PLAIN);
        gameBoard[3][9] = new BoardSquare(PLAIN);
        gameBoard[3][10] = new BoardSquare(PLAIN);
        gameBoard[3][11] = new BoardSquare(HALVE_LETTERS);
        gameBoard[3][12] = new BoardSquare(PLAIN);
        gameBoard[3][13] = new BoardSquare(PLAIN);
        gameBoard[3][14] = new BoardSquare(TILE_SWAP);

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

        gameBoard[7][0] = new BoardSquare(REMOVE_WORD);
        gameBoard[7][1] = new BoardSquare(PLAIN);
        gameBoard[7][2] = new BoardSquare(PLAIN);
        gameBoard[7][3] = new BoardSquare(TILE_SWAP);
        gameBoard[7][4] = new BoardSquare(PLAIN);
        gameBoard[7][5] = new BoardSquare(PLAIN);
        gameBoard[7][6] = new BoardSquare(PLAIN);
        gameBoard[7][7] = new BoardSquare(DOUBLE_WORD_SCORE); // CENTER OF BOARD
        gameBoard[7][8] = new BoardSquare(PLAIN);
        gameBoard[7][9] = new BoardSquare(PLAIN);
        gameBoard[7][10] = new BoardSquare(PLAIN);
        gameBoard[7][11] = new BoardSquare(SHUFFLE_WORD);
        gameBoard[7][12] = new BoardSquare(PLAIN);
        gameBoard[7][13] = new BoardSquare(PLAIN);
        gameBoard[7][14] = new BoardSquare(REMOVE_WORD);

        // Mirror top of board. Each square needs its own BoardSquare object: copying the row array
        // would share squares between mirrored rows, so a tile placed on row 8 would also appear on row 6.
        int j = 6;
        for (int i = 8; i < gameBoard.length && j >= 0; i++) {
            for (int k = 0; k < gameBoard[j].length; k++) {
                gameBoard[i][k] = new BoardSquare(gameBoard[j][k].getEffect());
            }
            j--;
        }

    }


    // Test to make sure that the gameboard is constructed properly
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        for (BoardSquare[] bs : this.gameBoard) {
            sb.append(Arrays.toString(bs)).append("\n");
        }

        return sb.toString();
    }

    /**
     * Places a submission's tiles and checks every word they form, validating as it goes.
     * If the move is valid, the tiles stay on the board. If not, they're rolled back,
     * leaving the board exactly as it was.
     */
    public boolean validateMove(Submission submission) {
        if (submission == null || submission.placements().isEmpty()) return false;

        Direction direction;
        try {
            direction = getMoveDirection(submission);
        } catch (InvalidMoveException e) {
            return false;
        }

        List<BoardPosition> placed = submission.positions();
        setTiles(submission.placements());
        boolean valid = false;
        try {
            List<FormedWord> words = findFormedWords(placed, direction);
            valid = !words.isEmpty() && words.stream()
                    .allMatch(word -> Dictionary.INSTANCE.validateWord(word.word()));

            // TODO: score each word in `words`
            return valid;
        } finally {
            // Runs on invalid words and on any exception, so a failed move never leaves tiles behind
            if (!valid) removeTiles(placed);
        }
    }

    /** Puts a submission's tiles on the board. Throws InvalidMoveException if the placements aren't a legal shape. */
    public void placeWord(Submission submission) {
        getMoveDirection(submission);
        setTiles(submission.placements());
    }

    /**
     * Walks the board to find every word a move creates. The placed tiles must already be on the board.

     * 1. Main word: walk along the word in the given direction.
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
    private List<FormedWord> findFormedWords(List<BoardPosition> placed, Direction direction) {
        List<FormedWord> words = new ArrayList<>();

        FormedWord mainWord = walkWord(placed.get(0), direction);
        if (mainWord.length() > 1) words.add(mainWord);

        Direction crossDirection = direction.perpendicular();
        for (BoardPosition position : placed) {
            FormedWord crossWord = walkWord(position, crossDirection);
            if (crossWord.length() > 1) words.add(crossWord);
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
            current = current.next(direction);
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
        while (isFilled(current.next(direction))) {
            current = current.next(direction);
        }
        return current;
    }

    /**
     * Checks that a submission's placements are a legal shape and returns the direction they run in.
     * Throws InvalidMoveException unless:
     *   - every tile is on the board, on an empty square, and no two tiles share a square;
     *   - all tiles are in one row (horizontal) or one column (vertical);
     *   - there are no empty squares between them. Squares holding existing tiles are fine: the player
     *     plays around those letters (they still count in the word), never over them.
     * A single tile is treated as horizontal. Either works, since the cross-direction walk finds the vertical word.
     */
    private Direction getMoveDirection(Submission submission) {
        List<BoardPosition> positions = submission.positions();
        if (positions.isEmpty()) throw new InvalidMoveException("No tiles placed");

        Set<BoardPosition> placed = new HashSet<>();
        for (BoardPosition position : positions) {
            if (!isOnBoard(position)) throw new InvalidMoveException("Tile placed off the board");
            if (getSquare(position).isFilled()) throw new InvalidMoveException("Square is already occupied");
            if (!placed.add(position)) throw new InvalidMoveException("Two tiles placed on the same square");
        }

        BoardPosition first = positions.get(0);
        Direction direction;
        if (positions.stream().allMatch(p -> p.row() == first.row())) direction = Direction.HORIZONTAL;
        else if (positions.stream().allMatch(p -> p.col() == first.col())) direction = Direction.VERTICAL;
        else throw new InvalidMoveException("Tiles must be in a single row or column");

        Comparator<BoardPosition> alongLine = direction == Direction.HORIZONTAL
                ? Comparator.comparingInt(BoardPosition::col)
                : Comparator.comparingInt(BoardPosition::row);
        BoardPosition start = Collections.min(positions, alongLine);
        BoardPosition end = Collections.max(positions, alongLine);
        for (BoardPosition current = start; !current.equals(end); current = current.next(direction)) {
            if (!placed.contains(current) && !getSquare(current).isFilled()) {
                throw new InvalidMoveException("Tiles can't have empty squares between them");
            }
        }

        return direction;
    }

    private void setTiles(List<TilePlacement> placements) {
        for (TilePlacement placement : placements) {
            getSquare(placement.position()).setTile(placement.tile());
        }
    }

    private void removeTiles(List<BoardPosition> positions) {
        for (BoardPosition position : positions) {
            getSquare(position).setTile(null);
        }
    }

    private BoardSquare getSquare(BoardPosition position) {
        return gameBoard[position.row()][position.col()];
    }

    private boolean isOnBoard(BoardPosition position) {
        return position.row() >= 0 && position.row() < gameBoard.length
                && position.col() >= 0 && position.col() < gameBoard[position.row()].length;
    }

    private boolean isFilled(BoardPosition position) {
        return isOnBoard(position) && getSquare(position).isFilled();
    }

    private boolean hasAdjacentTiles(Submission submission) {

        return false;
    }

    // Test gameBoard prints correctly
    public static void main(String[] args) {
        GameBoard gameBoardTest = new GameBoard();
        System.out.println(gameBoardTest);

    }

}
