package org.words.wordwar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.words.wordwar.game.GameHistory;

import java.util.UUID;

public interface GameHistoryRepository extends JpaRepository<GameHistory, UUID> {
}
