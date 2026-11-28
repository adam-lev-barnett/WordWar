package mechanics.turn;

import board.BoardPosition;
import tiles.LetterTile;

import java.util.Objects;

/** Tile + BoardSquare they're playing on */
public record TilePlacement(LetterTile tile, BoardPosition position) {

    public TilePlacement {
        Objects.requireNonNull(tile, "tile can't be null");
        Objects.requireNonNull(position, "position can't be null");
    }
}
