package org.words.wordwar.web.dto;

import java.util.UUID;

/**
 * The game as the UI sees it. Returned by GET /api/games/{gameId} and pushed to /topic/games/{gameId}
 * after every successful move.
 */
public record GameStateResponse(UUID gameId) {
    // TODO: board tiles and effects, both players' names and scores, whose turn it is.
    //  The pushed state goes to both players, so hands don't belong here.
}
