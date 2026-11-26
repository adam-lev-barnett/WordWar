package board;

import exceptions.InvalidBoardSquareException;
import tiles.LetterTile;

/** Main component that makes up the game board.
 *  Each square has an associated effect (or 'plain' effect) that affects the turn.
 *  List of effects is represented by the BoardSquareEffect enum*/
public class BoardSquare {
    boolean filled = false;
    BoardSquareEffect effect;
    LetterTile tile = null;

    public BoardSquare(BoardSquareEffect effect) {
        this.effect = effect;
    }

    public boolean isFilled() {
        return filled;
    }

    public void setFilled(boolean filled) {
        this.filled = filled;
    }

    public BoardSquareEffect getEffect() {
        return effect;
    }

    public void setEffect(BoardSquareEffect effect) throws InvalidBoardSquareException {
        if (effect == null) throw new InvalidBoardSquareException("Board square must have BoardSquareEffect");
        this.effect = effect;
    }

    public LetterTile getTile() {
        return tile;
    }

    /** Places a tile on this square, or clears it when tile is null. Keeps filled in sync. */
    public void setTile(LetterTile tile) {
        this.tile = tile;
        this.filled = tile != null;
    }

    @Override
    public String toString() {
        return this.effect.toString();
    }



}
