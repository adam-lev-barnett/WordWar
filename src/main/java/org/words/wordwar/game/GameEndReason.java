package org.words.wordwar.game;

/** Why a game ended, so the UI can explain the result: a player can win while behind on points. */
public enum GameEndReason {
    /** The bag ran out and each player has had their last turn. The higher score wins. */
    BAG_EMPTY,
    /** Three passes in a row. The higher score wins. */
    THREE_PASSES,
    /** A player gave up. Their opponent wins, whatever the scores. */
    RESIGNED,
    /** A player deleted their account. Their opponent wins, whatever the scores. */
    ACCOUNT_DELETED
}
