package mechanics.turn;

import board.BoardPosition;
import tiles.LetterTile;

import java.util.Objects;

/** One tile a player is placing this turn, and the square they're placing it on. */
public record TilePlacement(LetterTile tile, BoardPosition position) {

    public TilePlacement {
        Objects.requireNonNull(tile, "tile");
        Objects.requireNonNull(position, "position");
    }
}
