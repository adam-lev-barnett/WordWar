package org.words.wordwar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.words.wordwar.game.GameHistory;

import java.util.List;
import java.util.UUID;

public interface GameHistoryRepository extends JpaRepository<GameHistory, UUID> {

    /** Every finished game the username played in, as either player, most recent first. */
    @Query("select h from GameHistory h where h.player1Username = :username or h.player2Username = :username "
            + "order by h.finishedAt desc")
    List<GameHistory> findAllByUsername(@Param("username") String username);
}
