package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.auth.ChangePasswordRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.auth.LoginRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.auth.RegisterRequestDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.IAuthService;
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
public class AuthServiceImpl implements IAuthService {

    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional
    public AuthResponseDto registerPlayer(RegisterRequestDto request) {
        if (playerRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already taken: " + request.getUsername());
        }

        PlayerEntity playerEntity = PlayerEntity.builder()
                .username(request.getUsername())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .createdAt(LocalDateTime.now())
                .firstLogin(true)
                .build();

        playerRepository.save(playerEntity);
        log.info("Registered new player: {}", request.getUsername());

        String token = jwtUtil.generateToken(request.getUsername());

        return AuthResponseDto.builder()
                .token(token)
                .username(request.getUsername())
                .firstLogin(true)
                .build();
    }

    @Override
    @Transactional
    public AuthResponseDto authenticatePlayer(LoginRequestDto request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        PlayerEntity playerEntity = playerRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("Player not found: " + request.getUsername()));

        boolean wasFirstLogin = playerEntity.isFirstLogin();

        if (wasFirstLogin) {
            playerEntity.setFirstLogin(false);
            playerRepository.save(playerEntity);
        }

        String token = jwtUtil.generateToken(request.getUsername());

        return AuthResponseDto.builder()
                .token(token)
                .username(request.getUsername())
                .firstLogin(wasFirstLogin)
                .build();
    }

    @Override
    @Transactional
    public void changePassword(String username, ChangePasswordRequestDto request) {
        PlayerEntity playerEntity = playerRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Player not found: " + username));

        if (!passwordEncoder.matches(request.getCurrentPassword(), playerEntity.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }

        playerEntity.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        playerRepository.save(playerEntity);
        log.info("Password changed for player: {}", username);
    }
}
