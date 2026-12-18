package org.words.wordwar.dto;

/** POST /api/games: the opponent's username. The creator is the logged-in user. */
public record CreateGameRequest(String opponent) {
}
