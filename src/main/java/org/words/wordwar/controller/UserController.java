package org.words.wordwar.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.words.wordwar.dto.CreateUserRequest;
import org.words.wordwar.dto.UserResponse;
import org.words.wordwar.service.UserService;

import java.security.Principal;
import java.util.Map;

/** REST endpoints for users. Until login exists, creating a user only reserves a username. */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> createUser(@RequestBody CreateUserRequest request) {
        return Map.of("username", userService.createUser(request.username()));
    }

    /** The logged-in user and their wins, losses and draws. */
    @GetMapping("/me")
    public UserResponse getCurrentUser(Principal user) {
        return userService.getUser(user.getName());
    }

    /** Ends each of the user's games with the opponent winning, then deletes the user. Only for your own account. */
    @DeleteMapping("/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable String username, Principal user) {
        userService.deleteUser(username, user.getName());
    }
}
