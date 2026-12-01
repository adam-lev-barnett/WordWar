package org.words.wordwar.tiles;

import jakarta.persistence.Embeddable;
import org.words.wordwar.exceptions.InvalidPointValueException;
import org.words.wordwar.exceptions.InvalidTileException;

/** Tile representing a capital letter with a point value determined by the TileFactory.
 *  Stored as a value (letter + points) wherever it is: in the bag, a hand, or on the board. */
@Embeddable
public class LetterTile {

    private char letter;
    private int pointValue;

    // Used by TileFactory to change blank back on failed move
    boolean wasBlank;

    // For JPA
    protected LetterTile() {}

    public LetterTile(char letter, int pointValue) throws InvalidTileException, InvalidPointValueException {
        setLetter(letter);
        setPointValue(pointValue);
    }

    public int getPointValue() {
        return pointValue;
    }

    // Package protected so that only TileFactory has access
    void setPointValue(int pointValue) throws InvalidPointValueException {
        if (pointValue < 0 || pointValue > 10) throw new InvalidPointValueException();
        this.pointValue = pointValue;
    }

    public char getLetter() {
        return letter;
    }

    // By default, letters will be uppercase
    public void setLetter(char letter) throws InvalidTileException {
        boolean isLetter = (letter >= 'A' && letter <= 'Z') || (letter >= 'a' && letter <= 'z');
        if (!isLetter && letter != TileFactory.BLANK) {
            throw new InvalidTileException();
        }
        this.letter = Character.toUpperCase(letter);
    }

}




