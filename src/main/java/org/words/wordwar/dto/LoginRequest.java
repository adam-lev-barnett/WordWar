package org.words.wordwar.dto;

/** POST /api/auth/login: the username to log in as. Google OAuth 2 or phone login will replace this. */
public record LoginRequest(String username) {
}
