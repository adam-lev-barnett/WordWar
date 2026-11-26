import { useReducer, useCallback } from 'react';
import { BoardActionTypes, SquareEffect } from '../types/gameTypes';

const BOARD_SIZE = 15;

/**
 * Standard Scrabble-like board multiplier layout helper.
 */
function createInitialBoard() {
  const board = [];
  for (let r = 0; r < BOARD_SIZE; r++) {
    const row = [];
    for (let c = 0; c < BOARD_SIZE; c++) {
      let effect = SquareEffect.PLAIN;

      // Triple Word Score
      if ((r === 0 || r === 7 || r === 14) && (c === 0 || c === 7 || c === 14) && !(r === 7 && c === 7)) {
        effect = SquareEffect.TRIPLE_WORD_SCORE;
      }
      // Double Word Score
      else if (
        (r === c || r + c === 14) &&
        ((r >= 1 && r <= 4) || (r >= 10 && r <= 13))
      ) {
        effect = SquareEffect.DOUBLE_WORD_SCORE;
      }
      // Triple Letter Score
      else if (
        ((r === 1 || r === 13) && (c === 5 || c === 9)) ||
        ((r === 5 || r === 9) && (c === 1 || c === 5 || c === 9 || c === 13))
      ) {
        effect = SquareEffect.TRIPLE_LETTER_SCORE;
      }
      // Double Letter Score
      else if (
        ((r === 0 || r === 14) && (c === 3 || c === 11)) ||
        ((r === 2 || r === 12) && (c === 6 || c === 8)) ||
        ((r === 3 || r === 11) && (c === 0 || c === 7 || c === 14)) ||
        ((r === 6 || r === 8) && (c === 2 || c === 6 || c === 8 || c === 12)) ||
        (r === 7 && (c === 3 || c === 11))
      ) {
        effect = SquareEffect.DOUBLE_LETTER_SCORE;
      }

      row.push({
        row: r,
        col: c,
        effect,
        filled: false,
        tile: null,
      });
    }
    board.push(row);
  }
  return board;
}

const initialState = {
  board: createInitialBoard(),
  pendingTiles: [], // Tiles placed in the current turn before move submission
};

function gameBoardReducer(state, action) {
  switch (action.type) {
    case BoardActionTypes.PLACE_TILE: {
      const { row, col, tile } = action.payload;
      // TODO: Validate square is within bounds and not already filled
      const newBoard = state.board.map((r, rIdx) =>
        r.map((cell, cIdx) => {
          if (rIdx === row && cIdx === col) {
            return { ...cell, filled: true, tile };
          }
          return cell;
        })
      );

      return {
        ...state,
        board: newBoard,
        pendingTiles: [...state.pendingTiles, { row, col, tile }],
      };
    }

    case BoardActionTypes.REVERT_MOVE: {
      // TODO: Return pending tiles back to player rack and clear from board
      const pendingSet = new Set(
        state.pendingTiles.map((pt) => `${pt.row},${pt.col}`)
      );

      const revertedBoard = state.board.map((r, rIdx) =>
        r.map((cell, cIdx) => {
          if (pendingSet.has(`${rIdx},${cIdx}`)) {
            return { ...cell, filled: false, tile: null };
          }
          return cell;
        })
      );

      return {
        ...state,
        board: revertedBoard,
        pendingTiles: [],
      };
    }

    case BoardActionTypes.SYNC_BOARD_STATE: {
      const serverBoard = action.payload.board;
      // TODO: Map server BoardSquare[][] to local board representation if shapes differ
      return {
        ...state,
        board: serverBoard || state.board,
        pendingTiles: [],
      };
    }

    default:
      return state;
  }
}

/**
 * Hook providing board state transitions and reducer actions.
 */
export function useGameBoard() {
  const [state, dispatch] = useReducer(gameBoardReducer, initialState);

  const placeTile = useCallback((row, col, tile) => {
    dispatch({
      type: BoardActionTypes.PLACE_TILE,
      payload: { row, col, tile },
    });
  }, []);

  const revertMove = useCallback(() => {
    dispatch({ type: BoardActionTypes.REVERT_MOVE });
  }, []);

  const syncBoardState = useCallback((board) => {
    dispatch({
      type: BoardActionTypes.SYNC_BOARD_STATE,
      payload: { board },
    });
  }, []);

  return {
    board: state.board,
    pendingTiles: state.pendingTiles,
    placeTile,
    revertMove,
    syncBoardState,
    dispatch,
  };
}
