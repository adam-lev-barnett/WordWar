package org.words.wordwar.board;


import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Transient;
import org.words.wordwar.exceptions.InvalidBoardSquareException;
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

    // Squares whose effect has been used up: they play as plain squares. Stored, since the layout is rebuilt from code
    @ElementCollection
    @CollectionTable(name = "board_used_up_squares")
    private Set<BoardPosition> usedUpSquares = new HashSet<>();

    // Which layout the squares come from. Stored, so a loaded game rebuilds the same board
    @Enumerated(EnumType.STRING)
    @Column(name = "board_layout")
    private BoardLayout layout;

    /** Rows and columns on the board. */
    public static final int SIZE = 15;

    public static final BoardPosition CENTER = new BoardPosition(7, 7);

    /** The standard board. Also used by JPA, which then loads the stored layout over it. */
    public GameBoard() {
        this(BoardLayout.STANDARD);
    }

    public GameBoard(BoardLayout layout) {
        this.layout = layout;
    }

    /** The grid. Built from the layout and stored tiles the first time it's needed after a load. */
    private BoardSquare[][] getSquares() {
        if (gameBoard == null) gameBoard = rebuildSquares();
        return gameBoard;
    }

    /** Builds the grid: the fixed layout, minus any used-up effects, plus every stored tile. */
    private BoardSquare[][] rebuildSquares() {
        BoardSquare[][] squares = buildLayout();
        for (BoardPosition position : usedUpSquares) {
            makePlain(squares[position.row()][position.col()]);
        }
        for (TilePlacement placement : placedTiles) {
            squares[placement.position().row()][placement.position().col()].setTile(placement.tile());
        }
        return squares;
    }

    /** A fresh grid of empty squares with this board's layout. Every square is its own object. */
    private BoardSquare[][] buildLayout() {
        BoardSquare[][] squares = new BoardSquare[SIZE][SIZE];
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                squares[row][col] = new BoardSquare(layout.getEffect(row, col));
            }
        }
        return squares;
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

    /** Empties every square (NUKE). The next move is a first move again. */
    public void removeAllTiles() {
        for (TilePlacement placement : placedTiles) {
            getSquare(placement.position()).setTile(null);
        }
        placedTiles.clear();
    }

    /** Turns a square's effect off for the rest of the game: it plays as a plain square from now on. */
    public void useUpSquare(BoardPosition position) {
        usedUpSquares.add(position);
        makePlain(getSquare(position));
    }

    private static void makePlain(BoardSquare square) {
        try {
            square.setEffect(PLAIN);
        } catch (InvalidBoardSquareException e) {
            // Can't happen: PLAIN isn't null
            throw new IllegalStateException(e);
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
