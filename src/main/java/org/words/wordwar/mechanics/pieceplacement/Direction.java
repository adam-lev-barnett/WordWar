package org.words.wordwar.mechanics.pieceplacement;

public enum Direction {
    VERTICAL,
    HORIZONTAL;

    /** The other direction: the one cross words run in. */
    public Direction perpendicular() {
        return this == HORIZONTAL ? VERTICAL : HORIZONTAL;
    }
}
