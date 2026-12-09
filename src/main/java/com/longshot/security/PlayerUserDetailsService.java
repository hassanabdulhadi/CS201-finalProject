package com.longshot.security;

import com.longshot.model.Player;
import com.longshot.repository.PlayerRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlayerUserDetailsService implements UserDetailsService {

    private final PlayerRepository players;

    public PlayerUserDetailsService(PlayerRepository players) {
        this.players = players;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Player p = players.findByUsernameIgnoreCase(username).orElseThrow(() -> new UsernameNotFoundException("No such user"));
        return new User(p.getUsername(), p.getPasswordHash(), List.of(new SimpleGrantedAuthority("ROLE_PLAYER")));
    }
}
