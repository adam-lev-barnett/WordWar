package org.words.wordwar.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.words.wordwar.dto.GameStateResponse;

/**
 * Pushes a game's new state to everyone subscribed to /topic/games/{gameId}, once it's saved.
 * Waiting for the save means a client that reacts by asking for its hand gets the new one,
 * and a change that fails to save is never announced.
 */
@Component
public class GameBroadcaster {

    /** Published by GameService inside the transaction that changed the game. */
    public record GameChanged(GameStateResponse state) {}

    private final SimpMessagingTemplate messagingTemplate;

    public GameBroadcaster(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    // Runs after the transaction commits, and not at all if it rolls back
    @TransactionalEventListener
    public void broadcast(GameChanged event) {
        messagingTemplate.convertAndSend("/topic/games/" + event.state().gameId(), event.state());
    }
}
