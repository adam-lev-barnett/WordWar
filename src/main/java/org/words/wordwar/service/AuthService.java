package org.words.wordwar.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.words.wordwar.repository.UserRepository;
import org.words.wordwar.security.TokenService;

/** Logs users in by giving them a token. */
@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final TokenService tokenService;

    public AuthService(UserRepository userRepository, TokenService tokenService) {
        this.userRepository = userRepository;
        this.tokenService = tokenService;
    }

    /**
     * A stand-in until Google OAuth 2 or phone login: knowing a username is enough to log in as that user.
     * Those will replace this check; the token stays the same.
     */
    public String login(String username) {
        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing username");
        }
        if (!userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "No user with username " + username);
        }
        return tokenService.createToken(username);
    }
}
