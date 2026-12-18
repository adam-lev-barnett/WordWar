package org.words.wordwar.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.words.wordwar.dto.UserResponse;
import org.words.wordwar.repository.UserRepository;
import org.words.wordwar.user.User;

/** Creates users, so they can be named as players when a game is created, and deletes them. */
@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final GameService gameService;

    public UserService(UserRepository userRepository, GameService gameService) {
        this.userRepository = userRepository;
        this.gameService = gameService;
    }

    /** Usernames are how players are found (CreateGameRequest, the login token), so each one must be unique. */
    public String createUser(String username) {
        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing username");
        }
        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username " + username + " is already taken");
        }

        // No password until login exists
        User user = new User(username, null);
        userRepository.save(user);
        return user.getUsername();
    }

    /**
     * Deletes the user and their players (User.players cascades). Each of their games ends first,
     * with the opponent winning, and is kept only as a GameHistory.
     * Users can delete only their own account.
     */
    public void deleteUser(String username, String requestedBy) {
        // TODO: let an admin delete any account, once admins exist
        if (!username.equals(requestedBy)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete your own account");
        }

        User user = findUser(username);
        gameService.forfeitAllGames(user);
        userRepository.delete(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(String username) {
        return UserResponse.buildResponse(findUser(username));
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Could not find user with username " + username));
    }
}
