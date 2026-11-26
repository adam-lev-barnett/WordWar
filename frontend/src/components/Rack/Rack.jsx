import React from 'react';
import Tile from './Tile';
import styles from './Rack.module.css';

const RACK_CAPACITY = 7;

/**
 * 7-tile player rack component.
 *
 * @param {Object} props
 * @param {Array<{id: string, letter: string, points: number}>} props.tiles - Rack tiles
 */
export default function Rack({ tiles = [] }) {
  // Ensure we always render 7 slots
  const slots = Array.from({ length: RACK_CAPACITY }, (_, i) => tiles[i] || null);

  return (
    <div className={styles.rackContainer}>
      <div className={styles.rack}>
        {slots.map((tile, index) => (
          <div key={tile ? tile.id : `empty-slot-${index}`} className={styles.slot}>
            {tile && (
              <Tile
                id={tile.id}
                letter={tile.letter}
                points={tile.points}
              />
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
