import React from 'react';
import { useDroppable } from '@dnd-kit/core';
import { SquareEffect } from '../../types/gameTypes';
import Tile from '../Rack/Tile';
import styles from './Square.module.css';

const EFFECT_CLASS_MAP = {
  [SquareEffect.PLAIN]: styles.plain,
  [SquareEffect.DOUBLE_LETTER_SCORE]: styles.doubleLetter,
  [SquareEffect.TRIPLE_LETTER_SCORE]: styles.tripleLetter,
  [SquareEffect.DOUBLE_WORD_SCORE]: styles.doubleWord,
  [SquareEffect.TRIPLE_WORD_SCORE]: styles.tripleWord,
};

const EFFECT_LABEL_MAP = {
  [SquareEffect.PLAIN]: '',
  [SquareEffect.DOUBLE_LETTER_SCORE]: '2L',
  [SquareEffect.TRIPLE_LETTER_SCORE]: '3L',
  [SquareEffect.DOUBLE_WORD_SCORE]: '2W',
  [SquareEffect.TRIPLE_WORD_SCORE]: '3W',
};

export default function Square({ row, col, effect = SquareEffect.PLAIN, tile = null, filled = false }) {
  const squareId = `square-${row}-${col}`;
  const { setNodeRef, isOver } = useDroppable({
    id: squareId,
    data: { row, col, isSquare: true },
    disabled: filled,
  });

  const effectClass = EFFECT_CLASS_MAP[effect] || styles.plain;
  const effectLabel = EFFECT_LABEL_MAP[effect] || '';

  return (
    <div
      ref={setNodeRef}
      className={`${styles.square} ${effectClass} ${isOver ? styles.isOver : ''}`}
      data-row={row}
      data-col={col}
    >
      {tile ? (
        <Tile
          id={tile.id || `placed-${row}-${col}`}
          letter={tile.letter}
          points={tile.points}
          isPlaced={true}
        />
      ) : (
        effectLabel && <span className={styles.label}>{effectLabel}</span>
      )}
    </div>
  );
}
