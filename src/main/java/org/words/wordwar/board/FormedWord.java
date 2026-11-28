package org.words.wordwar.board;

import org.words.wordwar.mechanics.pieceplacement.Direction;

import java.util.List;

/**
 * A word found on the board by walking from a placed tile.
 * positions runs from the first letter to the last, so positions.get(i) holds word.charAt(i).
 * Keeping the positions (not just the word) lets scoring look up each square's tile and effect later.
 */
public record FormedWord(String word, Direction direction, List<BoardPosition> positions) {

    public FormedWord {
        positions = List.copyOf(positions);
    }

    public int length() {
        return positions.size();
    }
}
