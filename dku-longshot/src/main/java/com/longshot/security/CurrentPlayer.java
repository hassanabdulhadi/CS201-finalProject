package com.longshot.security;

import com.longshot.model.Player;
import com.longshot.service.PlayerService;
import com.vaadin.flow.spring.security.AuthenticationContext;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Resolves the logged-in player for the current Vaadin request. */
@Component
public class CurrentPlayer {

    private final AuthenticationContext auth;
    private final PlayerService players;

    public CurrentPlayer(AuthenticationContext auth, PlayerService players) {
        this.auth = auth;
        this.players = players;
    }

    public Optional<Player> get() {
        return auth.getAuthenticatedUser(UserDetails.class).flatMap(u -> players.findByUsername(u.getUsername()));
    }

    public Player require() {
        return get().orElseThrow(() -> new IllegalStateException("Not logged in"));
    }

    public void logout() { auth.logout(); }
}
