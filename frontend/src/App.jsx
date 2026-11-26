import React from 'react';
import GameView from './components/GameView';
import styles from './App.module.css';

export default function App() {
  return (
    <div className={styles.appContainer}>
      <main className={styles.mainContent}>
        <GameView gameId="game-demo-1" playerId="player-1" />
      </main>
    </div>
  );
}
