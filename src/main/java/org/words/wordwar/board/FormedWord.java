package org.words.wordwar.board;

import org.words.wordwar.mechanics.pieceplacement.Direction;

import java.util.List;

/**
 * A word placed on the board starting with the first letter of the word located at positions.getFirst() and last
 * letter at positions.getLast();
 */
public record FormedWord(String word, Direction direction, List<BoardPosition> positions) {

    public FormedWord {
        positions = List.copyOf(positions);
    }

    public int getLength() {
        return positions.size();
    }
}
