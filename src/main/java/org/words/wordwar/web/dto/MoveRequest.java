package org.words.wordwar.web.dto;

import java.util.List;

/**
 * POST /api/games/{gameId}/moves: the tiles the player is placing.
 * Tiles are referred to by their spot in the player's hand, never by letter or point value:
 * the server looks up its own tiles, so a client can't submit tiles it doesn't have.
 */
public record MoveRequest(List<Placement> placements) {

    /**
     * One tile from the hand (handIndex) onto a square (row, col).
     * blankLetter is the letter the player chose when the tile is a blank, and null for any other tile.
     */
    public record Placement(int handIndex, int row, int col, Character blankLetter) {
    }

}
