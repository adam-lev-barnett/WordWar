package org.words.wordwar.web.dto;

import java.util.List;

/**
 * POST /api/games/{gameId}/moves: the tiles the player is placing.
 * Tiles are referred to by their spot in the player's rack, never by letter or point value:
 * the server looks up its own tiles, so a client can't submit tiles it doesn't have.
 */
public record MoveRequest(List<Placement> placements) {

    /** One tile from the rack (rackIndex) onto a square (row, col). */
    public record Placement(int rackIndex, int row, int col) {
        // TODO: blank tiles need the letter the player chose
    }
}
