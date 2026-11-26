import React from 'react';
import styles from './ScoreBoard.module.css';

/**
 * Scoreboard and active turn indicator component.
 *
 * @param {Object} props
 * @param {number} props.p1Score
 * @param {number} props.p2Score
 * @param {string} props.currentTurnPlayerId
 * @param {string} [props.p1Id='Player 1']
 * @param {string} [props.p2Id='Player 2']
 * @param {string} [props.statusMessage='Game in progress']
 */
export default function ScoreBoard({
  p1Score = 0,
  p2Score = 0,
  currentTurnPlayerId = '',
  p1Id = 'Player 1',
  p2Id = 'Player 2',
  statusMessage = 'Game in progress',
}) {
  const isP1Turn = currentTurnPlayerId === p1Id;
  const isP2Turn = currentTurnPlayerId === p2Id;

  return (
    <div className={styles.scoreBoard}>
      <div className={`${styles.playerBox} ${isP1Turn ? styles.active : ''}`}>
        <span className={styles.playerName}>{p1Id}</span>
        <span className={styles.scoreValue}>{p1Score}</span>
      </div>

      <div className={styles.turnIndicator}>
        <span className={styles.turnBadge}>
          {currentTurnPlayerId ? `${currentTurnPlayerId}'s Turn` : 'Waiting for Turn'}
        </span>
        {statusMessage && <span className={styles.statusMessage}>{statusMessage}</span>}
      </div>

      <div className={`${styles.playerBox} ${isP2Turn ? styles.active : ''}`}>
        <span className={styles.playerName}>{p2Id}</span>
        <span className={styles.scoreValue}>{p2Score}</span>
      </div>
    </div>
  );
}
