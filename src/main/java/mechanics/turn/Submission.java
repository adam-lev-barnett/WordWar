package mechanics.turn;

import board.BoardPosition;
import tiles.LetterTile;

import java.util.List;

/**
 * The tiles a player is placing this turn, each with the square it goes on.
 * GameBoard checks that the placements form a legal move (one line, no empty gaps).
 */
public record Submission(List<TilePlacement> placements) {

    public Submission {
        // also rejects a null list or null entries
        placements = List.copyOf(placements);
    }

    public List<LetterTile> tiles() {
        return placements.stream().map(TilePlacement::tile).toList();
    }

    public List<BoardPosition> positions() {
        return placements.stream().map(TilePlacement::position).toList();
    }
}
