package org.words.wordwar.dto;

import java.util.List;

/** POST /api/games/{gameId}/exchange: the tiles to return to the bag, by their spot in the player's hand. */
public record ExchangeRequest(List<Integer> handIndexes) {
}
