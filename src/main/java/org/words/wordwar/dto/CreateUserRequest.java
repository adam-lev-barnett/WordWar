package org.words.wordwar.dto;

/** POST /api/users: the new user's username. There's no password until login exists. */
public record CreateUserRequest(String username) {
}
