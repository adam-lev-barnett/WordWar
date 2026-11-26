import React, { useState, useCallback } from 'react';
import { DndContext } from '@dnd-kit/core';
import Board from './Board/Board';
import Rack from './Rack/Rack';
import ScoreBoard from './Controls/ScoreBoard';
import ActionPanel from './Controls/ActionPanel';
import { useGameBoard } from '../hooks/useGameBoard';
import { useGameSocket } from '../hooks/useGameSocket';
import styles from './GameView.module.css';

// Default initial rack stub for prototyping
const DEFAULT_RACK = [
  { id: 'rack-0', letter: 'W', points: 4 },
  { id: 'rack-1', letter: 'O', points: 1 },
  { id: 'rack-2', letter: 'R', points: 1 },
  { id: 'rack-3', letter: 'D', points: 2 },
  { id: 'rack-4', letter: 'W', points: 4 },
  { id: 'rack-5', letter: 'A', points: 1 },
  { id: 'rack-6', letter: 'R', points: 1 },
];

/**
 * Root game view coordinator managing DndContext, game state, and networking hooks.
 */
export default function GameView({ gameId = 'game-1', playerId = 'player-1' }) {
  const { board, pendingTiles, placeTile, revertMove, syncBoardState } = useGameBoard();

  const [gameState, setGameState] = useState({
    p1Score: 0,
    p2Score: 0,
    currentTurnPlayerId: playerId,
    statusMessage: 'Your turn to play',
  });

  const [rackTiles, setRackTiles] = useState(DEFAULT_RACK);

  const handleStateUpdate = useCallback((payload) => {
    // Sync remote game state
    if (payload.board) {
      syncBoardState(payload.board);
    }
    setGameState((prev) => ({
      ...prev,
      p1Score: payload.p1Score ?? prev.p1Score,
      p2Score: payload.p2Score ?? prev.p2Score,
      currentTurnPlayerId: payload.currentTurnPlayerId ?? prev.currentTurnPlayerId,
      statusMessage: payload.statusMessage ?? prev.statusMessage,
    }));
  }, [syncBoardState]);

  const { isConnected, sendMove, sendPass } = useGameSocket(
    gameId,
    playerId,
    handleStateUpdate
  );

  const handleDragEnd = (event) => {
    const { active, over } = event;
    if (!over) return;

    const overData = over.data?.current;
    const activeData = active.data?.current;

    if (overData?.isSquare && activeData) {
      const { row, col } = overData;
      const tile = {
        id: active.id,
        letter: activeData.letter,
        points: activeData.points,
      };

      // Place on board
      placeTile(row, col, tile);

      // Remove from rack
      setRackTiles((prev) => prev.filter((t) => t.id !== active.id));
    }
  };

  const handleRevert = () => {
    // Return pending tiles to rack
    const restoredTiles = pendingTiles.map((pt) => pt.tile);
    setRackTiles((prev) => [...prev, ...restoredTiles]);
    revertMove();
  };

  const handlePlayMove = () => {
    if (pendingTiles.length === 0) return;

    // TODO: Determine move direction, starting row/col, and full word formation
    const firstTile = pendingTiles[0];
    const movePayload = {
      playerId,
      row: firstTile.row,
      col: firstTile.col,
      direction: 'HORIZONTAL',
      letters: pendingTiles.map((pt) => pt.tile.letter),
    };

    sendMove(movePayload);
  };

  const handlePassTurn = () => {
    sendPass();
  };

  return (
    <DndContext onDragEnd={handleDragEnd}>
      <div className={styles.gameView}>
        <header className={styles.header}>
          <h1 className={styles.title}>WordWar</h1>
          <div className={styles.connectionStatus}>
            <span
              className={`${styles.statusDot} ${isConnected ? styles.statusDotConnected : ''}`}
            />
            <span>{isConnected ? `Connected (Room: ${gameId})` : 'Disconnected'}</span>
          </div>
        </header>

        <ScoreBoard
          p1Score={gameState.p1Score}
          p2Score={gameState.p2Score}
          currentTurnPlayerId={gameState.currentTurnPlayerId}
          statusMessage={gameState.statusMessage}
        />

        <Board board={board} />

        <Rack tiles={rackTiles} />

        <ActionPanel
          onPlayMove={handlePlayMove}
          onPass={handlePassTurn}
          onRevert={handleRevert}
          canPlay={pendingTiles.length > 0}
          canRevert={pendingTiles.length > 0}
          disabled={!isConnected}
        />
      </div>
    </DndContext>
  );
}
