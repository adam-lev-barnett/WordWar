package org.words.wordwar.mechanics.turn;

import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.words.wordwar.mechanics.pieceplacement.Direction;
import org.words.wordwar.tiles.LetterTile;

import java.util.HashSet;
import java.util.List;

/**
 * The tiles a player is placing this turn, each with the square it goes on.
 * direction() checks the shape that doesn't depend on the board (one line, no shared squares).
 * GameBoard checks the rest: on the board, on empty squares, no empty gaps.
 */
public record Submission(List<TilePlacement> placements) {

    public Submission {
        // also rejects a null list or null entries
        placements = List.copyOf(placements);
    }

    public List<LetterTile> getTiles() {
        return placements.stream().map(TilePlacement::tile).toList();
    }

    public List<BoardPosition> getPositions() {
        return placements.stream().map(TilePlacement::position).toList();
    }

    /**
     * The direction the tiles run in: HORIZONTAL if they're all in one row, VERTICAL if all in one column.
     * A single tile counts as horizontal.
     */
    public Direction getDirection() {
        List<BoardPosition> positions = getPositions();
        if (positions.isEmpty()) throw new InvalidMoveException("No tiles placed");
        if (new HashSet<>(positions).size() != positions.size()) {
            throw new InvalidMoveException("Two tiles placed on the same square");
        }

        BoardPosition first = positions.getFirst();
        if (positions.stream().allMatch(p -> p.row() == first.row())) return Direction.HORIZONTAL;
        if (positions.stream().allMatch(p -> p.col() == first.col())) return Direction.VERTICAL;
        throw new InvalidMoveException("Tiles must be in a single row or column");
    }
}
