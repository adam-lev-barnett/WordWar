import { useEffect, useRef, useState, useCallback } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

/**
 * Hook managing real-time WebSocket/STOMP connection to WordWar backend.
 *
 * @param {string} gameId - Active game room ID
 * @param {string} playerId - Current player ID
 * @param {Function} onStateUpdate - Callback receiving GameStateResponse payloads
 */
export function useGameSocket(gameId, playerId, onStateUpdate) {
  const stompClientRef = useRef(null);
  const [isConnected, setIsConnected] = useState(false);
  const [connectionError, setConnectionError] = useState(null);

  useEffect(() => {
    if (!gameId) return;

    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      debug: (str) => {
        // Uncomment for socket debugging:
        // console.debug('[STOMP]', str);
      },
      onConnect: () => {
        setIsConnected(true);
        setConnectionError(null);

        // Subscribe to public game room broadcast topic
        client.subscribe(`/topic/game/${gameId}`, (message) => {
          try {
            const payload = JSON.parse(message.body);
            if (onStateUpdate) {
              onStateUpdate(payload);
            }
          } catch (err) {
            console.error('Failed to parse incoming GameStateResponse:', err);
          }
        });

        // Notify server of player joining the room
        client.publish({
          destination: `/app/game/${gameId}/join`,
          body: JSON.stringify({ playerId }),
        });
      },
      onStompError: (frame) => {
        console.error('Broker reported error: ' + frame.headers['message']);
        console.error('Additional details: ' + frame.body);
        setConnectionError(frame.headers['message']);
      },
      onWebSocketClose: () => {
        setIsConnected(false);
      },
    });

    client.activate();
    stompClientRef.current = client;

    return () => {
      if (stompClientRef.current) {
        stompClientRef.current.deactivate();
      }
    };
  }, [gameId, playerId, onStateUpdate]);

  /**
   * Submits a player move to the server.
   *
   * @param {import('../types/gameTypes').MoveRequest} move
   */
  const sendMove = useCallback((move) => {
    if (!stompClientRef.current || !stompClientRef.current.connected) {
      console.warn('Cannot send move: STOMP client is not connected.');
      return;
    }

    // TODO: Validate move payload before transmission
    stompClientRef.current.publish({
      destination: `/app/game/${gameId}/playMove`,
      body: JSON.stringify(move),
    });
  }, [gameId]);

  /**
   * Passes the player's turn.
   */
  const sendPass = useCallback(() => {
    if (!stompClientRef.current || !stompClientRef.current.connected) {
      console.warn('Cannot send pass: STOMP client is not connected.');
      return;
    }

    // TODO: Optional pass payload confirmation
    stompClientRef.current.publish({
      destination: `/app/game/${gameId}/pass`,
      body: JSON.stringify({ playerId }),
    });
  }, [gameId, playerId]);

  return {
    isConnected,
    connectionError,
    sendMove,
    sendPass,
  };
}
