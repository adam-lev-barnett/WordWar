package org.words.wordwar.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.words.wordwar.user.User;

public interface UserRepository extends JpaRepository<User, Long> {
}
