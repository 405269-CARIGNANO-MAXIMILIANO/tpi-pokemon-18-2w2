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
import ar.edu.utn.frc.tup.piii.services.InitialDeckService;
import ar.edu.utn.frc.tup.piii.services.PackService;
import ar.edu.utn.frc.tup.piii.utils.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock PlayerRepository playerRepository;
    @Mock PlayerProgressRepository playerProgressRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtUtil jwtUtil;
    @Mock PackService packService;
    @Mock InitialDeckService initialDeckService;

    @InjectMocks AuthServiceImpl authService;

    private PlayerEntity player;

    @BeforeEach
    void setUp() {
        player = PlayerEntity.builder()
                .id(UUID.randomUUID())
                .username("ash")
                .email("ash@pokemon.com")
                .passwordHash("hashed")
                .elo(750)
                .credits(100)
                .avatarUrl("https://img/ash.png")
                .firstLogin(false)
                .build();
    }

    // ── registerPlayer ────────────────────────────────────────────────────────

    @Test
    void registerPlayer_success() {
        RegisterRequestDto request = new RegisterRequestDto("ash", "password123", "ash@pokemon.com");

        when(playerRepository.existsByUsername("ash")).thenReturn(false);
        when(playerRepository.existsByEmail("ash@pokemon.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(playerRepository.save(any())).thenReturn(player);
        when(jwtUtil.generateToken("ash")).thenReturn("jwt-token");

        AuthResponseDto result = authService.registerPlayer(request);

        assertThat(result.getToken()).isEqualTo("jwt-token");
        assertThat(result.getUsername()).isEqualTo("ash");
        assertThat(result.getRankName()).isEqualTo("Bronze");
        assertThat(result.getElo()).isEqualTo(0);
        assertThat(result.isFirstLogin()).isTrue();
        verify(playerRepository).save(any(PlayerEntity.class));
        verify(playerProgressRepository).save(any(PlayerProgressEntity.class));
    }

    @Test
    void registerPlayer_usernameTaken_throws() {
        RegisterRequestDto request = new RegisterRequestDto("ash", "password123", "ash@pokemon.com");
        when(playerRepository.existsByUsername("ash")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerPlayer(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Username already taken");

        verify(playerRepository, never()).save(any());
    }

    @Test
    void registerPlayer_emailTaken_throws() {
        RegisterRequestDto request = new RegisterRequestDto("ash", "password123", "ash@pokemon.com");
        when(playerRepository.existsByUsername("ash")).thenReturn(false);
        when(playerRepository.existsByEmail("ash@pokemon.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerPlayer(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Email already in use");

        verify(playerRepository, never()).save(any());
    }

    // ── authenticatePlayer ────────────────────────────────────────────────────

    @Test
    void authenticatePlayer_byUsername_success() {
        LoginRequestDto request = new LoginRequestDto("ash", "password123");
        when(playerRepository.findByUsernameOrEmail("ash", "ash")).thenReturn(Optional.of(player));
        when(jwtUtil.generateToken("ash")).thenReturn("jwt-token");

        AuthResponseDto result = authService.authenticatePlayer(request);

        assertThat(result.getToken()).isEqualTo("jwt-token");
        assertThat(result.getElo()).isEqualTo(750);
        assertThat(result.getRankName()).isEqualTo("Silver");
        assertThat(result.getCredits()).isEqualTo(100);
        assertThat(result.isFirstLogin()).isFalse();
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void authenticatePlayer_firstLogin_clearsFlag() {
        player.setFirstLogin(true);
        LoginRequestDto request = new LoginRequestDto("ash", "password123");
        when(playerRepository.findByUsernameOrEmail("ash", "ash")).thenReturn(Optional.of(player));
        when(jwtUtil.generateToken("ash")).thenReturn("jwt-token");

        AuthResponseDto result = authService.authenticatePlayer(request);

        assertThat(result.isFirstLogin()).isTrue();
        verify(playerRepository).save(player);
        assertThat(player.isFirstLogin()).isFalse();
    }

    @Test
    void authenticatePlayer_playerNotFound_throws() {
        LoginRequestDto request = new LoginRequestDto("unknown", "password123");
        when(playerRepository.findByUsernameOrEmail("unknown", "unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.authenticatePlayer(request))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    // ── changePassword ────────────────────────────────────────────────────────

    @Test
    void changePassword_success() {
        ChangePasswordRequestDto request = new ChangePasswordRequestDto("oldPass", "newPass");
        when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));
        when(passwordEncoder.matches("oldPass", "hashed")).thenReturn(true);
        when(passwordEncoder.encode("newPass")).thenReturn("newHashed");

        authService.changePassword("ash", request);

        assertThat(player.getPasswordHash()).isEqualTo("newHashed");
        verify(playerRepository).save(player);
    }

    @Test
    void changePassword_wrongCurrentPassword_throws() {
        ChangePasswordRequestDto request = new ChangePasswordRequestDto("wrongPass", "newPass");
        when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));
        when(passwordEncoder.matches("wrongPass", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.changePassword("ash", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Current password is incorrect");

        verify(playerRepository, never()).save(any());
    }

    @Test
    void changePassword_playerNotFound_throws() {
        when(playerRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.changePassword("ghost", new ChangePasswordRequestDto("a", "b")))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    // ── checkUsername ─────────────────────────────────────────────────────────

    @Test
    void checkUsername_available_returnsTrue() {
        when(playerRepository.existsByUsername("newuser")).thenReturn(false);
        assertThat(authService.checkUsername("newuser")).isTrue();
    }

    @Test
    void checkUsername_taken_returnsFalse() {
        when(playerRepository.existsByUsername("ash")).thenReturn(true);
        assertThat(authService.checkUsername("ash")).isFalse();
    }

    // ── registerPlayer — id in response ──────────────────────────────────────

    @Test
    void registerPlayer_responseContainsPlayerId() {
        RegisterRequestDto request = new RegisterRequestDto("ash", "password123", "ash@pokemon.com");

        when(playerRepository.existsByUsername("ash")).thenReturn(false);
        when(playerRepository.existsByEmail("ash@pokemon.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(playerRepository.save(any())).thenReturn(player);
        when(jwtUtil.generateToken("ash")).thenReturn("jwt-token");

        AuthResponseDto result = authService.registerPlayer(request);

        assertThat(result.getId()).isEqualTo(player.getId());
        verify(playerProgressRepository).save(any(PlayerProgressEntity.class));
    }

    // ── authenticatePlayer — login by email ───────────────────────────────────

    @Test
    void authenticatePlayer_byEmail_success() {
        LoginRequestDto request = new LoginRequestDto("ash@pokemon.com", "password123");
        when(playerRepository.findByUsernameOrEmail("ash@pokemon.com", "ash@pokemon.com"))
                .thenReturn(Optional.of(player));
        when(jwtUtil.generateToken("ash")).thenReturn("jwt-token");

        AuthResponseDto result = authService.authenticatePlayer(request);

        assertThat(result.getToken()).isEqualTo("jwt-token");
        assertThat(result.getUsername()).isEqualTo("ash");
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    // ── changePassword — same password allowed ────────────────────────────────

    @Test
    void changePassword_newPasswordSameAsCurrent_succeeds() {
        ChangePasswordRequestDto request = new ChangePasswordRequestDto("oldPass", "oldPass");
        when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));
        when(passwordEncoder.matches("oldPass", "hashed")).thenReturn(true);
        when(passwordEncoder.encode("oldPass")).thenReturn("sameHashed");

        authService.changePassword("ash", request);

        assertThat(player.getPasswordHash()).isEqualTo("sameHashed");
        verify(playerRepository).save(player);
    }

    // ── toRankName (via authenticatePlayer) ───────────────────────────────────

    @Test
    void rankName_bronze() {
        player.setElo(0);
        when(playerRepository.findByUsernameOrEmail(anyString(), anyString())).thenReturn(Optional.of(player));
        when(jwtUtil.generateToken(anyString())).thenReturn("t");
        assertThat(authService.authenticatePlayer(new LoginRequestDto("ash", "p")).getRankName()).isEqualTo("Bronze");
    }

    @Test
    void rankName_silver() {
        player.setElo(500);
        when(playerRepository.findByUsernameOrEmail(anyString(), anyString())).thenReturn(Optional.of(player));
        when(jwtUtil.generateToken(anyString())).thenReturn("t");
        assertThat(authService.authenticatePlayer(new LoginRequestDto("ash", "p")).getRankName()).isEqualTo("Silver");
    }

    @Test
    void rankName_gold() {
        player.setElo(1000);
        when(playerRepository.findByUsernameOrEmail(anyString(), anyString())).thenReturn(Optional.of(player));
        when(jwtUtil.generateToken(anyString())).thenReturn("t");
        assertThat(authService.authenticatePlayer(new LoginRequestDto("ash", "p")).getRankName()).isEqualTo("Gold");
    }

    @Test
    void rankName_platinum() {
        player.setElo(1500);
        when(playerRepository.findByUsernameOrEmail(anyString(), anyString())).thenReturn(Optional.of(player));
        when(jwtUtil.generateToken(anyString())).thenReturn("t");
        assertThat(authService.authenticatePlayer(new LoginRequestDto("ash", "p")).getRankName()).isEqualTo("Platinum");
    }

    @Test
    void rankName_diamond() {
        player.setElo(2000);
        when(playerRepository.findByUsernameOrEmail(anyString(), anyString())).thenReturn(Optional.of(player));
        when(jwtUtil.generateToken(anyString())).thenReturn("t");
        assertThat(authService.authenticatePlayer(new LoginRequestDto("ash", "p")).getRankName()).isEqualTo("Diamond");
    }
}
