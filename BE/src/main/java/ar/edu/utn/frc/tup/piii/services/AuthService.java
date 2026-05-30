package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponse;
import ar.edu.utn.frc.tup.piii.dtos.auth.ChangePasswordRequest;
import ar.edu.utn.frc.tup.piii.dtos.auth.LoginRequest;
import ar.edu.utn.frc.tup.piii.dtos.auth.RegisterRequest;
import ar.edu.utn.frc.tup.piii.entities.Player;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Service handling player registration, authentication and password management.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    /**
     * Registers a new player, hashes their password, and returns a JWT token.
     *
     * @param request the registration request containing username and raw password
     * @return an AuthResponse with the JWT token and player metadata
     * @throws IllegalArgumentException if the username is already taken
     */
    @Transactional
    public AuthResponse registerPlayer(RegisterRequest request) {
        if (playerRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already taken: " + request.getUsername());
        }

        Player player = Player.builder()
                .username(request.getUsername())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .createdAt(LocalDateTime.now())
                .firstLogin(true)
                .build();

        playerRepository.save(player);
        log.info("Registered new player: {}", request.getUsername());

        String token = jwtUtil.generateToken(request.getUsername());

        return AuthResponse.builder()
                .token(token)
                .username(request.getUsername())
                .firstLogin(true)
                .build();
    }

    /**
     * Authenticates a player using their credentials and returns a JWT token.
     * On the first successful login, the firstLogin flag is cleared to false.
     *
     * @param request the login request containing username and raw password
     * @return an AuthResponse with the JWT token and the original firstLogin flag value
     */
    @Transactional
    public AuthResponse authenticatePlayer(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        Player player = playerRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("Player not found: " + request.getUsername()));

        boolean wasFirstLogin = player.isFirstLogin();

        if (wasFirstLogin) {
            player.setFirstLogin(false);
            playerRepository.save(player);
        }

        String token = jwtUtil.generateToken(request.getUsername());

        return AuthResponse.builder()
                .token(token)
                .username(request.getUsername())
                .firstLogin(wasFirstLogin)
                .build();
    }

    /**
     * Changes a player's password after verifying their current password.
     *
     * @param username the username of the authenticated player
     * @param request  the change-password request with current and new passwords
     * @throws UsernameNotFoundException if the player is not found
     * @throws IllegalArgumentException  if the current password does not match
     */
    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        Player player = playerRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Player not found: " + username));

        if (!passwordEncoder.matches(request.getCurrentPassword(), player.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }

        player.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        playerRepository.save(player);
        log.info("Password changed for player: {}", username);
    }
}
