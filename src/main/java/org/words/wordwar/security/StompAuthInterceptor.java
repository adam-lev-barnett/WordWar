package org.words.wordwar.security;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.words.wordwar.repository.GameRepository;

import java.security.Principal;
import java.util.UUID;

/**
 * Login for the WebSocket. The client sends its token as an "Authorization: Bearer <token>" header
 * on the STOMP CONNECT frame, and only a game's two players can subscribe to /topic/games/{gameId}.
 * Any frame refused here closes the connection with a STOMP ERROR frame.
 */
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String GAME_TOPIC_PREFIX = "/topic/games/";

    private final JwtDecoder jwtDecoder;
    private final GameRepository gameRepository;

    public StompAuthInterceptor(JwtDecoder jwtDecoder, GameRepository gameRepository) {
        this.jwtDecoder = jwtDecoder;
        this.gameRepository = gameRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) return message;

        switch (accessor.getCommand()) {
            case CONNECT -> accessor.setUser(authenticate(message, accessor.getFirstNativeHeader("Authorization")));
            case SUBSCRIBE -> checkCanSubscribe(message, accessor.getUser(), accessor.getDestination());
            case SEND -> {
                if (accessor.getUser() == null) throw new MessagingException(message, "Log in first");
            }
            default -> { }
        }
        return message;
    }

    private JwtAuthenticationToken authenticate(Message<?> message, String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            throw new MessagingException(message, "Log in first");
        }
        try {
            Jwt jwt = jwtDecoder.decode(authorization.substring(BEARER_PREFIX.length()));
            return new JwtAuthenticationToken(jwt);
        } catch (JwtException e) {
            throw new MessagingException(message, "Your login has expired or isn't valid. Log in again");
        }
    }

    /** A game's state goes only to its two players. */
    private void checkCanSubscribe(Message<?> message, Principal user, String destination) {
        if (user == null) throw new MessagingException(message, "Log in first");
        if (destination == null || !destination.startsWith(GAME_TOPIC_PREFIX)) return;

        UUID gameId;
        try {
            gameId = UUID.fromString(destination.substring(GAME_TOPIC_PREFIX.length()));
        } catch (IllegalArgumentException e) {
            throw new MessagingException(message, "No game at " + destination);
        }
        if (!gameRepository.hasPlayer(gameId, user.getName())) {
            throw new MessagingException(message, user.getName() + " is not a player in this game");
        }
    }
}
