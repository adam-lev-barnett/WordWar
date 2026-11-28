package org.words.wordwar.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * STOMP over WebSocket. Clients connect to /ws and subscribe to /topic/games/{gameId}
 * to get the game state pushed to them after every successful move.
 * Moves themselves are submitted over REST (GameController), so an invalid move's reason goes
 * straight back to the player who sent it.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // TODO: set allowed origins once the front end is served from its own origin
        registry.addEndpoint("/ws");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Server -> clients
        registry.enableSimpleBroker("/topic");
        // Clients -> server (@MessageMapping methods), if any are added later
        registry.setApplicationDestinationPrefixes("/app");
    }
}
