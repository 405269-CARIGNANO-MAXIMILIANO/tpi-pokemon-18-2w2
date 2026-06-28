package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.auth.ChangePasswordRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.auth.LoginRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.auth.RegisterRequestDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerProgressEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerProgressRepository;

import ar.edu.utn.frc.tup.piii.enums.PackType;

import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.AuthService;
import ar.edu.utn.frc.tup.piii.services.InitialDeckService;
import ar.edu.utn.frc.tup.piii.services.PackService;
import ar.edu.utn.frc.tup.piii.utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final PlayerRepository playerRepository;
    private final PlayerProgressRepository playerProgressRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final PackService packService;
    private final InitialDeckService initialDeckService;

    @Override
    @Transactional
    public AuthResponseDto registerPlayer(RegisterRequestDto request) {
        if (playerRepository.existsByUsername(request.getUsername())) {
            log.warn("Intento de registro con username ya existente: {}", request.getUsername());
            throw new IllegalArgumentException("Username already taken: " + request.getUsername());
        }
        if (playerRepository.existsByEmail(request.getEmail())) {
            log.warn("Intento de registro con email ya existente: {}", request.getEmail());
            throw new IllegalArgumentException("Email already in use: " + request.getEmail());
        }

        PlayerEntity player = PlayerEntity.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .createdAt(LocalDateTime.now())
                .firstLogin(true)
                .build();


        PlayerEntity saved = playerRepository.save(player);

        PlayerProgressEntity progress = PlayerProgressEntity.builder()
                .player(saved)
                .level(1)
                .experience(0)
                .experienceToNext(100)
                .soloModeUnlocked(false)
                .versusModeUnlocked(false)
                .tradeUnlocked(false)
                .build();
        playerProgressRepository.save(progress);


        log.info("Registered new player: {}", request.getUsername());

        initialDeckService.assignInitialDeck(saved.getId());
        packService.createPendingPack(saved.getId(), PackType.WELCOME);

        String token = jwtUtil.generateToken(request.getUsername());

        return AuthResponseDto.builder()
                .id(saved.getId())
                .token(token)
                .username(player.getUsername())
                .email(player.getEmail())
                .avatarUrl(player.getAvatarUrl())
                .firstLogin(true)
                .elo(0)
                .rankName(toRankName(0))
                .credits(0)
                .build();
    }

    @Override
    @Transactional
    public AuthResponseDto authenticatePlayer(LoginRequestDto request) {
        PlayerEntity player = playerRepository
                .findByUsernameOrEmail(request.getIdentifier(), request.getIdentifier())
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Player not found: " + request.getIdentifier()));

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(player.getUsername(), request.getPassword()));

        boolean wasFirstLogin = player.isFirstLogin();
        if (wasFirstLogin) {
            player.setFirstLogin(false);
            playerRepository.save(player);
        }

        String token = jwtUtil.generateToken(player.getUsername());

        return AuthResponseDto.builder()
                .id(player.getId())
                .token(token)
                .username(player.getUsername())
                .email(player.getEmail())
                .avatarUrl(player.getAvatarUrl())
                .firstLogin(wasFirstLogin)
                .elo(player.getElo())
                .rankName(toRankName(player.getElo()))
                .credits(player.getCredits())
                .build();
    }

    @Override
    @Transactional
    public void changePassword(String username, ChangePasswordRequestDto request) {
        PlayerEntity player = playerRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Player not found: " + username));

        if (!passwordEncoder.matches(request.getCurrentPassword(), player.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }

        player.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        playerRepository.save(player);
        log.info("Password changed for player: {}", username);
    }

    @Override
    public boolean checkUsername(String username) {
        return !playerRepository.existsByUsername(username);
    }

    private String toRankName(int elo) {
        if (elo >= 2000) return "Diamond";
        if (elo >= 1500) return "Platinum";
        if (elo >= 1000) return "Gold";
        if (elo >= 500)  return "Silver";
        return "Bronze";
    }
}
