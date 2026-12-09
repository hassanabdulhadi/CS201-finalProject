package com.longshot.repository;

import com.longshot.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    Optional<Player> findByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCase(String username);
}
