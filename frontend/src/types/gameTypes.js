/**
 * Game board orientation enum matching backend Direction
 */
export const Direction = Object.freeze({
  HORIZONTAL: 'HORIZONTAL',
  VERTICAL: 'VERTICAL',
});

/**
 * Board square bonus effect types
 */
export const SquareEffect = Object.freeze({
  PLAIN: 'PLAIN',
  DOUBLE_LETTER_SCORE: 'DOUBLE_LETTER_SCORE',
  TRIPLE_LETTER_SCORE: 'TRIPLE_LETTER_SCORE',
  DOUBLE_WORD_SCORE: 'DOUBLE_WORD_SCORE',
  TRIPLE_WORD_SCORE: 'TRIPLE_WORD_SCORE',
});

/**
 * Action types for the useGameBoard reducer
 */
export const BoardActionTypes = Object.freeze({
  PLACE_TILE: 'PLACE_TILE',
  REVERT_MOVE: 'REVERT_MOVE',
  SYNC_BOARD_STATE: 'SYNC_BOARD_STATE',
});

/**
 * @typedef {Object} MoveRequest
 * @property {string} playerId
 * @property {number} row
 * @property {number} col
 * @property {('HORIZONTAL'|'VERTICAL')} direction
 * @property {string[]} letters
 */

/**
 * @typedef {Object} GameStateResponse
 * @property {string} gameId
 * @property {Array<Array<Object>>} board
 * @property {number} p1Score
 * @property {number} p2Score
 * @property {string} currentTurnPlayerId
 * @property {string} statusMessage
 */

/**
 * @typedef {Object} GameNotification
 * @property {string} message
 * @property {string} targetPlayerId
 */
