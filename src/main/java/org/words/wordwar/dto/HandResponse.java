package org.words.wordwar.dto;

import org.words.wordwar.player.Player;
import org.words.wordwar.tiles.LetterTile;

import java.util.ArrayList;
import java.util.List;

/**
 * GET /api/games/{gameId}/hand: the requesting player's own hand, in order.
 * Moves and exchanges name tiles by their handIndex, so the UI needs it to build a request.
 */
public record HandResponse(List<TileView> tiles) {

    /** One tile in the hand. An unplayed blank's letter is TileFactory.BLANK ('#'). */
    public record TileView(int handIndex, char letter, int points) {}

    public static HandResponse buildResponse(Player player) {
        List<TileView> tiles = new ArrayList<>();
        List<LetterTile> hand = player.getHand();
        for (int handIndex = 0; handIndex < hand.size(); handIndex++) {
            LetterTile tile = hand.get(handIndex);
            tiles.add(new TileView(handIndex, tile.getLetter(), tile.getPointValue()));
        }
        return new HandResponse(tiles);
    }
}
