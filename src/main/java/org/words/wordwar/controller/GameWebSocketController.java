package org.words.wordwar.controller;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;
import org.words.wordwar.dto.MoveRequest;

@Controller
public class GameWebSocketController {

    // TODO: Inject SimpMessagingTemplate or GameSessionService

    /**
     * Player join room event.
     */
    @MessageMapping("/game/{gameId}/join")
    public void join(@DestinationVariable String gameId, @Payload String playerId) {
        // TODO: Handle player join room event and broadcast updated room state
    }

    /**
     * Receive move payload and broadcast board state.
     */
    @MessageMapping("/game/{gameId}/playMove")
    public void playMove(@DestinationVariable String gameId, @Payload MoveRequest moveRequest) {
        // TODO: Validate move, execute placement on GameBoard, and broadcast GameStateResponse to /topic/game/{gameId}
    }

    /**
     * Pass turn event.
     */
    @MessageMapping("/game/{gameId}/pass")
    public void pass(@DestinationVariable String gameId, @Payload String playerId) {
        // TODO: Handle pass turn event, alternate active player, and broadcast GameStateResponse
    }
}
