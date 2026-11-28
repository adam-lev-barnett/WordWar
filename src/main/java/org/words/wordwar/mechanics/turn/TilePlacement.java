package org.words.wordwar.mechanics.turn;

import jakarta.persistence.Embeddable;
import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.tiles.LetterTile;

import java.util.Objects;

/** Tile + BoardSquare they're playing on. Also how GameBoard stores the tiles on the board. */
@Embeddable
public record TilePlacement(LetterTile tile, BoardPosition position) {

    public TilePlacement {
        Objects.requireNonNull(tile, "tile can't be null");
        Objects.requireNonNull(position, "position can't be null");
    }
}
