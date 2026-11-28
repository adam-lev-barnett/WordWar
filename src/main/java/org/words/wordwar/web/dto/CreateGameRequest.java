package org.words.wordwar.web.dto;

/** POST /api/games: the two players' usernames. */
public record CreateGameRequest(String player1, String player2) {
}
