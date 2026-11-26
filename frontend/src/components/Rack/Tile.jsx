import React from 'react';
import { useDraggable } from '@dnd-kit/core';
import { CSS } from '@dnd-kit/utilities';
import styles from './Tile.module.css';

/**
 * Draggable letter tile component.
 *
 * @param {Object} props
 * @param {string} props.id - Unique identifier for dnd-kit tracking
 * @param {string} props.letter - Single character displayed on the tile
 * @param {number} props.points - Point value for the letter
 * @param {boolean} [props.isPlaced=false] - Whether tile is placed on the board
 */
export default function Tile({ id, letter, points = 1, isPlaced = false }) {
  const { attributes, listeners, setNodeRef, transform, isDragging } = useDraggable({
    id,
    data: { letter, points, id },
    disabled: isPlaced,
  });

  const style = transform
    ? {
        transform: CSS.Translate.toString(transform),
        zIndex: 999,
      }
    : undefined;

  return (
    <div
      ref={setNodeRef}
      style={style}
      className={`${styles.tile} ${isDragging ? styles.isDragging : ''} ${isPlaced ? styles.placed : ''}`}
      {...listeners}
      {...attributes}
    >
      <span className={styles.letter}>{letter}</span>
      {points !== undefined && <span className={styles.points}>{points}</span>}
    </div>
  );
}
