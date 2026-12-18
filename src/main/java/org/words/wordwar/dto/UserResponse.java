package org.words.wordwar.dto;

import org.words.wordwar.user.User;

/** GET /api/users/me: the logged-in user and their record. */
public record UserResponse(String username, int wins, int losses, int draws) {

    public static UserResponse buildResponse(User user) {
        return new UserResponse(
                user.getUsername(),
                user.getRecord().getWins(),
                user.getRecord().getLosses(),
                user.getRecord().getDraws());
    }
}
