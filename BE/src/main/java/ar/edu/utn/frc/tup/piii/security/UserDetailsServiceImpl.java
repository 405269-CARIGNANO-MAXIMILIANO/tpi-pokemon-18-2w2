package ar.edu.utn.frc.tup.piii.security;

import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Spring Security UserDetailsService implementation that loads players from the database.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final PlayerRepository playerRepository;

    /**
     * Loads a player by username for Spring Security authentication.
     *
     * @param username the username to look up
     * @return UserDetails populated from the player record
     * @throws UsernameNotFoundException if no player with that username exists
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return playerRepository.findByUsername(username)
                .map(player -> User.withUsername(player.getUsername())
                        .password(player.getPasswordHash())
                        .roles("PLAYER")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Player not found: " + username));
    }
}
