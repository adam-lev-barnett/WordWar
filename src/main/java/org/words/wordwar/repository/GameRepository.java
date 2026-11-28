package org.words.wordwar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.words.wordwar.game.Game;

import java.util.UUID;

public interface GameRepository extends JpaRepository<Game, UUID> {
}
