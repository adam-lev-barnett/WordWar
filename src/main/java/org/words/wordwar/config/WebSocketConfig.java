package org.words.wordwar.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.words.wordwar.security.StompAuthInterceptor;

/**
 * STOMP over WebSocket. Clients connect to /ws and subscribe to /topic/games/{gameId}
 * to get the game state pushed to them after every successful move.
 * Moves themselves are submitted over REST (GameController), so an invalid move's reason goes
 * straight back to the player who sent it.
 * Clients log in on CONNECT and can subscribe only to their own games (StompAuthInterceptor).
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final StompAuthInterceptor stompAuthInterceptor;
    private final String[] allowedOrigins;

    public WebSocketConfig(StompAuthInterceptor stompAuthInterceptor,
                           @Value("${wordwar.allowed-origins:}") String[] allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
        this.stompAuthInterceptor = stompAuthInterceptor;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // The same origins as the REST API (SecurityConfig)
        registry.addEndpoint("/ws").setAllowedOrigins(allowedOrigins);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Server -> clients
        registry.enableSimpleBroker("/topic");
        // Clients -> server (@MessageMapping methods), if any are added later
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(stompAuthInterceptor);
    }
}
