package org.words.wordwar.dto;

import org.words.wordwar.mechanics.pieceplacement.Direction;
import java.util.List;

/**
 * Immutable transport schema for a player's move submission.
 */
public record MoveRequest(
        String playerId,
        int row,
        int col,
        Direction direction,
        List<Character> letters
) {}
