package ar.edu.utn.frc.tup.piii.security;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceImplTest {

    @Mock
    private PlayerRepository playerRepository;

    @InjectMocks
    private UserDetailsServiceImpl userDetailsService;

    @Test
    void loadUserByUsername_playerFound_returnsUserDetails() {
        PlayerEntity player = new PlayerEntity();
        player.setId(UUID.randomUUID());
        player.setUsername("ash");
        player.setPasswordHash("$2a$10$hash");

        when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));

        UserDetails result = userDetailsService.loadUserByUsername("ash");

        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("ash");
        assertThat(result.getPassword()).isEqualTo("$2a$10$hash");
        assertThat(result.getAuthorities()).hasSize(1);
        assertThat(result.getAuthorities().iterator().next().getAuthority()).isEqualTo("ROLE_PLAYER");
    }

    @Test
    void loadUserByUsername_playerNotFound_throwsUsernameNotFoundException() {
        when(playerRepository.findByUsername("misty")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("misty"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("misty");
    }

    @Test
    void loadUserByUsername_callsRepositoryWithCorrectUsername() {
        when(playerRepository.findByUsername("brock")).thenReturn(Optional.empty());

        try {
            userDetailsService.loadUserByUsername("brock");
        } catch (UsernameNotFoundException ignored) {
        }

        verify(playerRepository).findByUsername("brock");
    }
}
