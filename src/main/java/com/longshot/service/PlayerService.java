package com.longshot.service;

import com.longshot.game.GameClock;
import com.longshot.game.GameException;
import com.longshot.model.Player;
import com.longshot.repository.PlayerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.regex.Pattern;

/** Accounts. Passwords are stored only as BCrypt hashes. */
@Service
public class PlayerService {

    private static final Pattern USERNAME = Pattern.compile("^[a-zA-Z0-9_]{3,20}$");

    private final PlayerRepository players;
    private final PasswordEncoder encoder;
    private final GameClock clock;

    public PlayerService(PlayerRepository players, PasswordEncoder encoder, GameClock clock) {
        this.players = players;
        this.encoder = encoder;
        this.clock = clock;
    }

    @Transactional
    public Player register(String username, String displayName, String password) {
        String u = username == null ? "" : username.trim();
        if (!USERNAME.matcher(u).matches()) {
            throw new GameException("Username must be 3-20 letters, digits or underscores.");
        }
        if (players.existsByUsernameIgnoreCase(u)) {
            throw new GameException("That username is taken.");
        }
        if (password == null || password.length() < 8 || password.length() > 72
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new GameException("Password must be 8-72 characters and contain a letter and a digit.");
        }
        String d = displayName == null || displayName.isBlank() ? u : displayName.trim();
        if (d.length() > 40) d = d.substring(0, 40);
        return players.save(new Player(u, d, encoder.encode(password), clock.now()));
    }

    public Optional<Player> findByUsername(String username) { return players.findByUsernameIgnoreCase(username); }
}
