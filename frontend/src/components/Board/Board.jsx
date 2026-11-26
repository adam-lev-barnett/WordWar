import React from 'react';
import Square from './Square';
import styles from './Board.module.css';

/**
 * 15x15 CSS Grid game board component.
 *
 * @param {Object} props
 * @param {Array<Array<Object>>} props.board - 15x15 matrix of board square states
 */
export default function Board({ board }) {
  return (
    <div className={styles.boardContainer}>
      <div className={styles.board}>
        {board && board.map((row, rIdx) =>
          row.map((cell, cIdx) => (
            <Square
              key={`${rIdx}-${cIdx}`}
              row={rIdx}
              col={cIdx}
              effect={cell.effect}
              filled={cell.filled}
              tile={cell.tile}
            />
          ))
        )}
      </div>
    </div>
  );
}
