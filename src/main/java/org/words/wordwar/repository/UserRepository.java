package org.words.wordwar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.words.wordwar.user.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String s);

    boolean existsByUsername(String username);
}
