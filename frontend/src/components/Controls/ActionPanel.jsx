import React from 'react';
import styles from './ActionPanel.module.css';

/**
 * Action panel for move submission, pass, and recall/revert actions.
 *
 * @param {Object} props
 * @param {Function} props.onPlayMove - Handler for submitting current move
 * @param {Function} props.onPass - Handler for passing turn
 * @param {Function} props.onRevert - Handler for returning pending tiles to rack
 * @param {boolean} [props.canPlay=false] - Whether play action is enabled
 * @param {boolean} [props.canRevert=false] - Whether revert action is enabled
 * @param {boolean} [props.disabled=false] - Whether actions are disabled (e.g. not user's turn)
 */
export default function ActionPanel({
  onPlayMove,
  onPass,
  onRevert,
  canPlay = false,
  canRevert = false,
  disabled = false,
}) {
  return (
    <div className={styles.actionPanel}>
      <button
        type="button"
        className={`${styles.button} ${styles.revertButton}`}
        onClick={onRevert}
        disabled={disabled || !canRevert}
      >
        Recall Tiles
      </button>

      <button
        type="button"
        className={`${styles.button} ${styles.passButton}`}
        onClick={onPass}
        disabled={disabled}
      >
        Pass Turn
      </button>

      <button
        type="button"
        className={`${styles.button} ${styles.playButton}`}
        onClick={onPlayMove}
        disabled={disabled || !canPlay}
      >
        Play Move
      </button>
    </div>
  );
}
