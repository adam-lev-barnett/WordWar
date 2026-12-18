package org.words.wordwar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.words.wordwar.game.Game;
import org.words.wordwar.user.User;

import java.util.List;
import java.util.UUID;

public interface GameRepository extends JpaRepository<Game, UUID> {

    /** Every game the user is playing in, as either player. */
    @Query("select g from Game g where g.p1.user = :user or g.p2.user = :user")
    List<Game> findAllByUser(@Param("user") User user);

    /** Whether the game exists and the username is one of its two players. */
    @Query("select count(g) > 0 from Game g where g.id = :gameId and (g.p1.name = :username or g.p2.name = :username)")
    boolean hasPlayer(@Param("gameId") UUID gameId, @Param("username") String username);
}
