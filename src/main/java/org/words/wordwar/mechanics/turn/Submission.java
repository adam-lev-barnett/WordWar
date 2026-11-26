package org.words.wordwar.mechanics.turn;

import org.words.wordwar.mechanics.pieceplacement.Direction;
import org.words.wordwar.tiles.LetterTile;

import java.util.List;

public record Submission(List<LetterTile> tiles, int row, int col, Direction direction) {
}
