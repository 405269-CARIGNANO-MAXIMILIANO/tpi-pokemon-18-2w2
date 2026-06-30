package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdatePlayerRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerCollectionCardDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.exception.InsufficientCreditsException;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProgressResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerSummaryDto;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerProgressEntity;
import ar.edu.utn.frc.tup.piii.enums.GameStatusEnum;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCollectionRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerProgressRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import ar.edu.utn.frc.tup.piii.utils.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PlayerServiceImpl")
class PlayerServiceImplTest {

    @Mock PlayerRepository playerRepository;
    @Mock PlayerProgressRepository playerProgressRepository;
    @Mock PlayerCollectionRepository playerCollectionRepository;
    @Mock GameRepository gameRepository;
    @Mock CardCacheService cardCacheService;
    @Mock JwtUtil jwtUtil;
    @Mock ApplicationEventPublisher eventPublisher;

    @InjectMocks PlayerServiceImpl playerService;

    private PlayerEntity player;

    @BeforeEach
    void setUp() {
        player = PlayerEntity.builder()
                .id(UUID.randomUUID())
                .username("ash")
                .email("ash@pokemon.com")
                .avatarUrl("https://img/ash.png")
                .elo(750)
                .credits(100)
                .build();
    }

    // ── updateProfile ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateProfile")
    class UpdateProfile {

        @Test
        @DisplayName("should update username, email and avatarUrl and return new JWT")
        void shouldUpdateProfileSuccessfully() {
            UpdatePlayerRequestDto dto = new UpdatePlayerRequestDto("misty", "misty@pokemon.com", "https://img/misty.png");

            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));
            when(playerRepository.existsByUsername("misty")).thenReturn(false);
            when(playerRepository.existsByEmail("misty@pokemon.com")).thenReturn(false);
            when(playerRepository.save(any())).thenReturn(player);
            when(jwtUtil.generateToken("misty")).thenReturn("new-jwt");

            AuthResponseDto result = playerService.updateProfile("ash", dto);

            assertThat(result.getToken()).isEqualTo("new-jwt");
            assertThat(result.getUsername()).isEqualTo("misty");
            assertThat(result.getEmail()).isEqualTo("misty@pokemon.com");
            assertThat(result.getAvatarUrl()).isEqualTo("https://img/misty.png");
            assertThat(result.getId()).isEqualTo(player.getId());
            verify(playerRepository).save(player);
        }

        @Test
        @DisplayName("should allow keeping the same username without conflict check")
        void shouldNotConflictWhenUsernameIsUnchanged() {
            UpdatePlayerRequestDto dto = new UpdatePlayerRequestDto("ash", "new@pokemon.com", null);

            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));
            when(playerRepository.existsByEmail("new@pokemon.com")).thenReturn(false);
            when(playerRepository.save(any())).thenReturn(player);
            when(jwtUtil.generateToken("ash")).thenReturn("jwt");

            playerService.updateProfile("ash", dto);

            verify(playerRepository, never()).existsByUsername("ash");
        }

        @Test
        @DisplayName("should allow keeping the same email without conflict check")
        void shouldNotConflictWhenEmailIsUnchanged() {
            UpdatePlayerRequestDto dto = new UpdatePlayerRequestDto("newname", "ash@pokemon.com", null);

            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));
            when(playerRepository.existsByUsername("newname")).thenReturn(false);
            when(playerRepository.save(any())).thenReturn(player);
            when(jwtUtil.generateToken("newname")).thenReturn("jwt");

            playerService.updateProfile("ash", dto);

            verify(playerRepository, never()).existsByEmail("ash@pokemon.com");
        }

        @Test
        @DisplayName("should clear avatarUrl when null is provided")
        void shouldClearAvatarUrlWhenNull() {
            UpdatePlayerRequestDto dto = new UpdatePlayerRequestDto("ash", "ash@pokemon.com", null);

            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));
            when(playerRepository.save(any())).thenReturn(player);
            when(jwtUtil.generateToken("ash")).thenReturn("jwt");

            playerService.updateProfile("ash", dto);

            assertThat(player.getAvatarUrl()).isNull();
            verify(playerRepository).save(player);
        }

        @Test
        @DisplayName("should throw UsernameNotFoundException when player does not exist")
        void shouldThrowWhenPlayerNotFound() {
            when(playerRepository.findByUsername("ghost")).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    playerService.updateProfile("ghost", new UpdatePlayerRequestDto("ghost", "g@p.com", null))
            ).isInstanceOf(UsernameNotFoundException.class);

            verify(playerRepository, never()).save(any());
        }

        @Test
        @DisplayName("should throw 409 when new username is already taken by another player")
        void shouldThrowConflictWhenUsernameIsTaken() {
            UpdatePlayerRequestDto dto = new UpdatePlayerRequestDto("brock", "ash@pokemon.com", null);

            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));
            when(playerRepository.existsByUsername("brock")).thenReturn(true);

            assertThatThrownBy(() -> playerService.updateProfile("ash", dto))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.CONFLICT));

            verify(playerRepository, never()).save(any());
        }

        @Test
        @DisplayName("should throw 409 when new email is already in use by another player")
        void shouldThrowConflictWhenEmailIsInUse() {
            UpdatePlayerRequestDto dto = new UpdatePlayerRequestDto("ash", "brock@pokemon.com", null);

            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));
            when(playerRepository.existsByEmail("brock@pokemon.com")).thenReturn(true);

            assertThatThrownBy(() -> playerService.updateProfile("ash", dto))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.CONFLICT));

            verify(playerRepository, never()).save(any());
        }

        @Test
        @DisplayName("should return correct rank name based on current elo")
        void shouldReturnCorrectRankNameInResponse() {
            player.setElo(1200);
            UpdatePlayerRequestDto dto = new UpdatePlayerRequestDto("ash", "ash@pokemon.com", null);

            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));
            when(playerRepository.save(any())).thenReturn(player);
            when(jwtUtil.generateToken("ash")).thenReturn("jwt");

            AuthResponseDto result = playerService.updateProfile("ash", dto);

            assertThat(result.getRankName()).isEqualTo("Gold");
        }
    }

    // ── deductCredits ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("deductCredits")
    class DeductCredits {

        @Test
        @DisplayName("should deduct the amount from the player's credits")
        void shouldDeductCreditsSuccessfully() {
            when(playerRepository.findById(player.getId())).thenReturn(Optional.of(player));

            playerService.deductCredits(player.getId(), 40);

            assertThat(player.getCredits()).isEqualTo(60);
            verify(playerRepository).save(player);
        }

        @Test
        @DisplayName("should throw InsufficientCreditsException when player does not have enough credits")
        void shouldThrowWhenNotEnoughCredits() {
            when(playerRepository.findById(player.getId())).thenReturn(Optional.of(player));

            assertThatThrownBy(() -> playerService.deductCredits(player.getId(), 200))
                    .isInstanceOf(InsufficientCreditsException.class);

            verify(playerRepository, never()).save(any());
        }

        @Test
        @DisplayName("should throw UsernameNotFoundException when player does not exist")
        void shouldThrowWhenPlayerNotFound() {
            UUID unknownId = UUID.randomUUID();
            when(playerRepository.findById(unknownId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> playerService.deductCredits(unknownId, 50))
                    .isInstanceOf(UsernameNotFoundException.class);

            verify(playerRepository, never()).save(any());
        }
    }

    // ── getPlayerCollection ───────────────────────────────────────────────────

    @Nested
    @DisplayName("getPlayerCollection")
    class GetPlayerCollection {

        private CardResponseDto buildCard(String id, String name) {
            return new CardResponseDto(id, name, "Pokémon", List.of("Basic"),
                    "60", List.of("Fire"), null, null, null, null, null, null, "Common", null);
        }

        private PlayerCollectionEntity buildEntry(String cardId, int quantity) {
            return PlayerCollectionEntity.builder()
                    .id(UUID.randomUUID())
                    .playerId(player.getId())
                    .cardId(cardId)
                    .quantity(quantity)
                    .build();
        }

        @Test
        @DisplayName("should return all owned cards with their quantities")
        void shouldReturnCollectionWithQuantities() {
            // Arrange
            CardResponseDto card1 = buildCard("xy1-1", "Charmander");
            CardResponseDto card2 = buildCard("xy1-2", "Charmeleon");
            PlayerCollectionEntity entry1 = buildEntry("xy1-1", 3);
            PlayerCollectionEntity entry2 = buildEntry("xy1-2", 1);

            when(playerCollectionRepository.findByPlayerId(player.getId()))
                    .thenReturn(List.of(entry1, entry2));
            when(cardCacheService.findCardById("xy1-1")).thenReturn(Optional.of(card1));
            when(cardCacheService.findCardById("xy1-2")).thenReturn(Optional.of(card2));

            // Act
            List<PlayerCollectionCardDto> result = playerService.getPlayerCollection(player.getId());

            // Assert
            assertThat(result).hasSize(2);
            assertThat(result.get(0).card().id()).isEqualTo("xy1-1");
            assertThat(result.get(0).quantity()).isEqualTo(3);
            assertThat(result.get(1).card().id()).isEqualTo("xy1-2");
            assertThat(result.get(1).quantity()).isEqualTo(1);
        }

        @Test
        @DisplayName("should return empty list when player has no cards")
        void shouldReturnEmptyListWhenCollectionIsEmpty() {
            // Arrange
            when(playerCollectionRepository.findByPlayerId(player.getId()))
                    .thenReturn(Collections.emptyList());

            // Act
            List<PlayerCollectionCardDto> result = playerService.getPlayerCollection(player.getId());

            // Assert
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("should skip cards whose id is not found in the cache")
        void shouldSkipCardsMissingFromCache() {
            // Arrange
            PlayerCollectionEntity validEntry   = buildEntry("xy1-1", 2);
            PlayerCollectionEntity missingEntry = buildEntry("ghost-99", 1);

            when(playerCollectionRepository.findByPlayerId(player.getId()))
                    .thenReturn(List.of(validEntry, missingEntry));
            when(cardCacheService.findCardById("xy1-1"))
                    .thenReturn(Optional.of(buildCard("xy1-1", "Charmander")));
            when(cardCacheService.findCardById("ghost-99"))
                    .thenReturn(Optional.empty());

            // Act
            List<PlayerCollectionCardDto> result = playerService.getPlayerCollection(player.getId());

            // Assert
            assertThat(result).hasSize(1);
            assertThat(result.get(0).card().id()).isEqualTo("xy1-1");
        }
    }

    // ── getPlayerProfile ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("getPlayerProfile")
    class GetPlayerProfile {

        @Test
        @DisplayName("should return profile when player exists")
        void shouldReturnProfileWhenPlayerFound() {
            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));

            PlayerProfileResponseDto result = playerService.getPlayerProfile("ash");

            assertThat(result.id()).isEqualTo(player.getId());
            assertThat(result.username()).isEqualTo("ash");
            assertThat(result.email()).isEqualTo("ash@pokemon.com");
            assertThat(result.elo()).isEqualTo(750);
            assertThat(result.rankName()).isEqualTo("Silver");
            assertThat(result.credits()).isEqualTo(100);
        }

        @Test
        @DisplayName("should throw UsernameNotFoundException when player not found")
        void shouldThrowWhenPlayerNotFound() {
            when(playerRepository.findByUsername("ghost")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> playerService.getPlayerProfile("ghost"))
                    .isInstanceOf(UsernameNotFoundException.class);
        }

        @Test
        @DisplayName("should return Diamond rank for elo >= 2000")
        void shouldReturnDiamondRankForHighElo() {
            player.setElo(2500);
            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));

            PlayerProfileResponseDto result = playerService.getPlayerProfile("ash");

            assertThat(result.rankName()).isEqualTo("Diamond");
        }

        @Test
        @DisplayName("should return Platinum rank for elo >= 1500")
        void shouldReturnPlatinumRankForMidHighElo() {
            player.setElo(1700);
            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));

            PlayerProfileResponseDto result = playerService.getPlayerProfile("ash");

            assertThat(result.rankName()).isEqualTo("Platinum");
        }

        @Test
        @DisplayName("should return Gold rank for elo >= 1000")
        void shouldReturnGoldRankForMidElo() {
            player.setElo(1200);
            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));

            PlayerProfileResponseDto result = playerService.getPlayerProfile("ash");

            assertThat(result.rankName()).isEqualTo("Gold");
        }

        @Test
        @DisplayName("should return Bronze rank for elo < 500")
        void shouldReturnBronzeRankForLowElo() {
            player.setElo(0);
            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));

            PlayerProfileResponseDto result = playerService.getPlayerProfile("ash");

            assertThat(result.rankName()).isEqualTo("Bronze");
        }
    }

    // ── getPlayerById ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getPlayerById")
    class GetPlayerById {

        @Test
        @DisplayName("should return summary when player exists")
        void shouldReturnSummaryWhenPlayerFound() {
            when(playerRepository.findById(player.getId())).thenReturn(Optional.of(player));

            PlayerSummaryDto result = playerService.getPlayerById(player.getId());

            assertThat(result.id()).isEqualTo(player.getId());
            assertThat(result.username()).isEqualTo("ash");
        }

        @Test
        @DisplayName("should throw 404 when player not found")
        void shouldThrowWhenPlayerNotFound() {
            UUID unknownId = UUID.randomUUID();
            when(playerRepository.findById(unknownId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> playerService.getPlayerById(unknownId))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));
        }
    }

    // ── getPlayerProgress ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("getPlayerProgress")
    class GetPlayerProgress {

        @Test
        @DisplayName("should return progress when found")
        void shouldReturnProgressWhenFound() {
            PlayerProgressEntity progress = PlayerProgressEntity.builder()
                    .playerId(player.getId())
                    .level(5)
                    .experience(200)
                    .experienceToNext(700)
                    .soloModeUnlocked(true)
                    .versusModeUnlocked(false)
                    .tradeUnlocked(false)
                    .build();

            when(playerProgressRepository.findByPlayerId(player.getId())).thenReturn(Optional.of(progress));

            PlayerProgressResponseDto result = playerService.getPlayerProgress(player.getId());

            assertThat(result.level()).isEqualTo(5);
            assertThat(result.experience()).isEqualTo(200);
            assertThat(result.experienceToNext()).isEqualTo(700);
            assertThat(result.soloModeUnlocked()).isTrue();
            assertThat(result.versusModeUnlocked()).isFalse();
            assertThat(result.tradeUnlocked()).isFalse();
        }

        @Test
        @DisplayName("should throw IllegalStateException when progress not found")
        void shouldThrowWhenProgressNotFound() {
            when(playerProgressRepository.findByPlayerId(player.getId())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> playerService.getPlayerProgress(player.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Progress not found");
        }
    }

    // ── addCredits ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("addCredits")
    class AddCredits {

        @Test
        @DisplayName("should add credits to player's balance")
        void shouldAddCreditsSuccessfully() {
            when(playerRepository.findById(player.getId())).thenReturn(Optional.of(player));

            playerService.addCredits(player.getId(), 50);

            assertThat(player.getCredits()).isEqualTo(150);
            verify(playerRepository).save(player);
        }

        @Test
        @DisplayName("should throw UsernameNotFoundException when player not found")
        void shouldThrowWhenPlayerNotFound() {
            UUID unknownId = UUID.randomUUID();
            when(playerRepository.findById(unknownId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> playerService.addCredits(unknownId, 100))
                    .isInstanceOf(UsernameNotFoundException.class);

            verify(playerRepository, never()).save(any());
        }
    }

    // ── findActiveGameId ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("findActiveGameId")
    class FindActiveGameId {

        @Test
        @DisplayName("should return game id when an ongoing game exists")
        void shouldReturnGameIdWhenOngoingGameExists() {
            GameEntity game = GameEntity.builder()
                    .id(UUID.randomUUID())
                    .player1Id(player.getId())
                    .gameState(GameStatusEnum.ACTIVE)
                    .build();
            when(gameRepository.findOngoingGamesByPlayer(player.getId())).thenReturn(List.of(game));

            Optional<UUID> result = playerService.findActiveGameId(player.getId());

            assertThat(result).isPresent();
            assertThat(result.get()).isEqualTo(game.getId());
        }

        @Test
        @DisplayName("should return empty when no ongoing games exist")
        void shouldReturnEmptyWhenNoOngoingGames() {
            when(gameRepository.findOngoingGamesByPlayer(player.getId())).thenReturn(Collections.emptyList());

            Optional<UUID> result = playerService.findActiveGameId(player.getId());

            assertThat(result).isEmpty();
        }
    }

    // ── deleteAccount ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("deleteAccount")
    class DeleteAccount {

        @Test
        @DisplayName("should delete the player when found")
        void shouldDeletePlayerSuccessfully() {
            when(playerRepository.findByUsername("ash")).thenReturn(Optional.of(player));

            playerService.deleteAccount("ash");

            verify(playerRepository).delete(player);
        }

        @Test
        @DisplayName("should throw UsernameNotFoundException when player does not exist")
        void shouldThrowWhenPlayerNotFound() {
            when(playerRepository.findByUsername("ghost")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> playerService.deleteAccount("ghost"))
                    .isInstanceOf(UsernameNotFoundException.class);

            verify(playerRepository, never()).delete(any());
        }
    }
}
