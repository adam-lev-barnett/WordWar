package org.words.wordwar.dto;

import org.words.wordwar.board.BoardSquare;

/**
 * Immutable transport schema representing the current board and game state.
 */
public record GameStateResponse(
        String gameId,
        BoardSquare[][] board,
        int p1Score,
        int p2Score,
        String currentTurnPlayerId,
        String statusMessage
) {}
