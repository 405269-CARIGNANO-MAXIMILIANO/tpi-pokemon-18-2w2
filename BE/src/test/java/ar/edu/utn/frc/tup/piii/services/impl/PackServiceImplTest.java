package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.pack.PackHistoryEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PendingPackDto;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.entities.PackEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.enums.PackStatus;
import ar.edu.utn.frc.tup.piii.enums.PackType;
import ar.edu.utn.frc.tup.piii.exception.FreePackNotAvailableException;
import ar.edu.utn.frc.tup.piii.exception.InsufficientCreditsException;
import ar.edu.utn.frc.tup.piii.exception.PackNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.PackRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCollectionRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import ar.edu.utn.frc.tup.piii.services.FreePackCooldownService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ar.edu.utn.frc.tup.piii.services.impl.PackServiceImpl.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PackServiceImpl")
class PackServiceImplTest {

    @Mock private PackRepository packRepository;
    @Mock private PlayerCollectionRepository playerCollectionRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private CardCacheService cardCacheService;
    @Mock private FreePackCooldownService freePackCooldownService;
    @Spy  private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private PackServiceImpl packService;

    // ── helpers ────────────────────────────────────────────────────────────────

    private PackEntity pendingPack(UUID playerId, PackType type) {
        return PackEntity.builder()
                .id(UUID.randomUUID())
                .playerId(playerId)
                .packType(type)
                .status(PackStatus.PENDING)
                .openedAt(LocalDateTime.now())
                .build();
    }

    private CardResponseDto card(String id) {
        return new CardResponseDto(id, "Card " + id, "Pokémon", List.of(), "60",
                List.of("Fire"), null, List.of(), List.of(), List.of(), List.of(),
                List.of(), "Common", null);
    }

    private List<CardResponseDto> cardPool(int size) {
        List<CardResponseDto> pool = new java.util.ArrayList<>();
        for (int i = 0; i < size; i++) pool.add(card("id-" + i));
        return pool;
    }

    // ── createPendingPack ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("createPendingPack")
    class CreatePendingPack {

        @Test
        @DisplayName("saves a PENDING pack and returns PendingPackDto")
        void savesAndReturnsPendingDto() {
            UUID playerId = UUID.randomUUID();
            PackEntity saved = pendingPack(playerId, PackType.WELCOME);
            when(packRepository.save(any())).thenReturn(saved);

            PendingPackDto result = packService.createPendingPack(playerId, PackType.WELCOME);

            assertThat(result.packId()).isEqualTo(saved.getId());
            assertThat(result.packType()).isEqualTo(PackType.WELCOME);

            ArgumentCaptor<PackEntity> captor = ArgumentCaptor.forClass(PackEntity.class);
            verify(packRepository).save(captor.capture());
            assertThat(captor.getValue().getStatus()).isEqualTo(PackStatus.PENDING);
            assertThat(captor.getValue().getCardsObtained()).isNull();
        }

        @Test
        @DisplayName("works for every PackType")
        void worksForEveryPackType() {
            UUID playerId = UUID.randomUUID();
            for (PackType type : PackType.values()) {
                PackEntity saved = pendingPack(playerId, type);
                when(packRepository.save(any())).thenReturn(saved);

                PendingPackDto dto = packService.createPendingPack(playerId, type);
                assertThat(dto.packType()).isEqualTo(type);
            }
        }
    }

    // ── claimFreePack ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("claimFreePack")
    class ClaimFreePack {

        @Test
        @DisplayName("grants a FREE pending pack and registers the cooldown")
        void grantsPackAndRegistersCooldown() {
            UUID playerId = UUID.randomUUID();
            when(freePackCooldownService.canClaimFreePack(playerId)).thenReturn(true);
            PackEntity saved = pendingPack(playerId, PackType.FREE);
            when(packRepository.save(any())).thenReturn(saved);

            PendingPackDto result = packService.claimFreePack(playerId);

            assertThat(result.packType()).isEqualTo(PackType.FREE);
            verify(freePackCooldownService).registerClaim(playerId);
        }

        @Test
        @DisplayName("throws FreePackNotAvailableException when cooldown is active")
        void throwsWhenCooldownActive() {
            UUID playerId = UUID.randomUUID();
            when(freePackCooldownService.canClaimFreePack(playerId)).thenReturn(false);
            when(freePackCooldownService.getStatus(playerId))
                    .thenReturn(new ar.edu.utn.frc.tup.piii.dtos.pack.FreePackStatusResponseDto(false, 300, LocalDateTime.now().plusHours(5)));

            assertThatThrownBy(() -> packService.claimFreePack(playerId))
                    .isInstanceOf(FreePackNotAvailableException.class);
            verify(packRepository, never()).save(any());
        }
    }

    // ── purchasePack ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("purchasePack")
    class PurchasePack {

        @Test
        @DisplayName("deducts BASIC_PRICE and grants a BASIC pack")
        void deductsCreditsAndGrantsBasicPack() {
            UUID playerId = UUID.randomUUID();
            PlayerEntity player = new PlayerEntity();
            player.setCredits(200);
            when(playerRepository.findById(playerId)).thenReturn(Optional.of(player));
            PackEntity saved = pendingPack(playerId, PackType.BASIC);
            when(packRepository.save(any())).thenReturn(saved);

            PendingPackDto result = packService.purchasePack(playerId, PackType.BASIC);

            assertThat(result.packType()).isEqualTo(PackType.BASIC);
            assertThat(player.getCredits()).isEqualTo(200 - BASIC_PRICE);
            verify(playerRepository).save(player);
        }

        @Test
        @DisplayName("deducts ADVANCED_PRICE and grants an ADVANCED pack")
        void deductsCreditsAndGrantsAdvancedPack() {
            UUID playerId = UUID.randomUUID();
            PlayerEntity player = new PlayerEntity();
            player.setCredits(500);
            when(playerRepository.findById(playerId)).thenReturn(Optional.of(player));
            PackEntity saved = pendingPack(playerId, PackType.ADVANCED);
            when(packRepository.save(any())).thenReturn(saved);

            PendingPackDto result = packService.purchasePack(playerId, PackType.ADVANCED);

            assertThat(result.packType()).isEqualTo(PackType.ADVANCED);
            assertThat(player.getCredits()).isEqualTo(500 - ADVANCED_PRICE);
        }

        @Test
        @DisplayName("throws InsufficientCreditsException when player lacks credits")
        void throwsWhenNotEnoughCredits() {
            UUID playerId = UUID.randomUUID();
            PlayerEntity player = new PlayerEntity();
            player.setCredits(50);
            when(playerRepository.findById(playerId)).thenReturn(Optional.of(player));

            assertThatThrownBy(() -> packService.purchasePack(playerId, PackType.BASIC))
                    .isInstanceOf(InsufficientCreditsException.class);
            verify(packRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws IllegalArgumentException for non-purchasable pack types")
        void throwsForNonPurchasableTypes() {
            UUID playerId = UUID.randomUUID();

            assertThatThrownBy(() -> packService.purchasePack(playerId, PackType.FREE))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> packService.purchasePack(playerId, PackType.WELCOME))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> packService.purchasePack(playerId, PackType.LEVEL_UP))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    // ── openPendingPack ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("openPendingPack")
    class OpenPendingPack {

        @Test
        @DisplayName("selects cards, adds them to collection, marks pack OPENED")
        void opensPackSuccessfully() {
            UUID playerId = UUID.randomUUID();
            PackEntity pack = pendingPack(playerId, PackType.BASIC);
            when(packRepository.findById(pack.getId())).thenReturn(Optional.of(pack));

            List<CardResponseDto> pool = cardPool(20);
            when(cardCacheService.searchCards(null, null, null, null, 0, Integer.MAX_VALUE))
                    .thenReturn(pool);
            when(playerCollectionRepository.findByPlayerIdAndCardId(eq(playerId), any()))
                    .thenReturn(Optional.empty());

            PackOpenResponseDto result = packService.openPendingPack(playerId, pack.getId());

            assertThat(result.cardsObtained()).hasSize(BASIC_CARD_COUNT);
            assertThat(pack.getStatus()).isEqualTo(PackStatus.OPENED);
            assertThat(pack.getCardsObtained()).isNotNull();
            verify(playerCollectionRepository, times(BASIC_CARD_COUNT)).save(any());
        }

        @Test
        @DisplayName("increments quantity when player already owns the card")
        void incrementsQuantityForDuplicateCards() {
            UUID playerId = UUID.randomUUID();
            PackEntity pack = pendingPack(playerId, PackType.FREE);
            when(packRepository.findById(pack.getId())).thenReturn(Optional.of(pack));

            List<CardResponseDto> pool = cardPool(5);
            when(cardCacheService.searchCards(null, null, null, null, 0, Integer.MAX_VALUE))
                    .thenReturn(pool);

            PlayerCollectionEntity existing = PlayerCollectionEntity.builder()
                    .playerId(playerId).cardId("id-0").quantity(2).build();
            when(playerCollectionRepository.findByPlayerIdAndCardId(eq(playerId), eq("id-0")))
                    .thenReturn(Optional.of(existing));
            when(playerCollectionRepository.findByPlayerIdAndCardId(eq(playerId), argThat(id -> !id.equals("id-0"))))
                    .thenReturn(Optional.empty());

            packService.openPendingPack(playerId, pack.getId());

            assertThat(existing.getQuantity()).isEqualTo(3);
        }

        @Test
        @DisplayName("throws PackNotFoundException when pack does not belong to the player")
        void throwsWhenPackBelongsToAnotherPlayer() {
            UUID playerId = UUID.randomUUID();
            UUID packId = UUID.randomUUID();
            PackEntity pack = pendingPack(UUID.randomUUID(), PackType.BASIC);
            when(packRepository.findById(packId)).thenReturn(Optional.of(pack));

            assertThatThrownBy(() -> packService.openPendingPack(playerId, packId))
                    .isInstanceOf(PackNotFoundException.class);
        }

        @Test
        @DisplayName("throws PackNotFoundException when pack does not exist")
        void throwsWhenPackNotFound() {
            UUID playerId = UUID.randomUUID();
            UUID packId = UUID.randomUUID();
            when(packRepository.findById(packId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> packService.openPendingPack(playerId, packId))
                    .isInstanceOf(PackNotFoundException.class);
        }

        @Test
        @DisplayName("throws IllegalStateException when pack is already opened")
        void throwsWhenAlreadyOpened() {
            UUID playerId = UUID.randomUUID();
            PackEntity pack = PackEntity.builder()
                    .id(UUID.randomUUID())
                    .playerId(playerId)
                    .packType(PackType.BASIC)
                    .status(PackStatus.OPENED)
                    .cardsObtained("[\"id-0\"]")
                    .openedAt(LocalDateTime.now())
                    .build();
            when(packRepository.findById(pack.getId())).thenReturn(Optional.of(pack));

            assertThatThrownBy(() -> packService.openPendingPack(playerId, pack.getId()))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("selects WELCOME_CARD_COUNT cards for a WELCOME pack")
        void selectsCorrectCountForWelcomePack() {
            UUID playerId = UUID.randomUUID();
            PackEntity pack = pendingPack(playerId, PackType.WELCOME);
            when(packRepository.findById(pack.getId())).thenReturn(Optional.of(pack));
            when(cardCacheService.searchCards(null, null, null, null, 0, Integer.MAX_VALUE))
                    .thenReturn(cardPool(50));
            when(playerCollectionRepository.findByPlayerIdAndCardId(eq(playerId), any()))
                    .thenReturn(Optional.empty());

            PackOpenResponseDto result = packService.openPendingPack(playerId, pack.getId());

            assertThat(result.cardsObtained()).hasSize(WELCOME_CARD_COUNT);
        }

        @Test
        @DisplayName("selects all available cards when pool is smaller than requested count")
        void capsSelectionAtPoolSize() {
            UUID playerId = UUID.randomUUID();
            PackEntity pack = pendingPack(playerId, PackType.WELCOME);
            when(packRepository.findById(pack.getId())).thenReturn(Optional.of(pack));
            when(cardCacheService.searchCards(null, null, null, null, 0, Integer.MAX_VALUE))
                    .thenReturn(cardPool(3));
            when(playerCollectionRepository.findByPlayerIdAndCardId(eq(playerId), any()))
                    .thenReturn(Optional.empty());

            PackOpenResponseDto result = packService.openPendingPack(playerId, pack.getId());

            assertThat(result.cardsObtained()).hasSize(3);
        }
    }

    // ── getPendingPacks ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getPendingPacks")
    class GetPendingPacks {

        @Test
        @DisplayName("returns all PENDING packs for the player")
        void returnsPendingPacks() {
            UUID playerId = UUID.randomUUID();
            List<PackEntity> packs = List.of(
                    pendingPack(playerId, PackType.WELCOME),
                    pendingPack(playerId, PackType.FREE)
            );
            when(packRepository.findByPlayerIdAndStatusOrderByOpenedAtDesc(playerId, PackStatus.PENDING))
                    .thenReturn(packs);

            List<PendingPackDto> result = packService.getPendingPacks(playerId);

            assertThat(result).hasSize(2);
        }

        @Test
        @DisplayName("returns empty list when no pending packs exist")
        void returnsEmptyListWhenNoPendingPacks() {
            UUID playerId = UUID.randomUUID();
            when(packRepository.findByPlayerIdAndStatusOrderByOpenedAtDesc(playerId, PackStatus.PENDING))
                    .thenReturn(List.of());

            assertThat(packService.getPendingPacks(playerId)).isEmpty();
        }
    }

    // ── getHistory ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getHistory")
    class GetHistory {

        @Test
        @DisplayName("returns opened packs with resolved card details")
        void returnsOpenedPackHistory() throws Exception {
            UUID playerId = UUID.randomUUID();
            CardResponseDto c1 = card("id-0");
            String json = new ObjectMapper().writeValueAsString(List.of("id-0"));

            PackEntity opened = PackEntity.builder()
                    .id(UUID.randomUUID())
                    .playerId(playerId)
                    .packType(PackType.BASIC)
                    .status(PackStatus.OPENED)
                    .cardsObtained(json)
                    .openedAt(LocalDateTime.now())
                    .build();

            when(packRepository.findByPlayerIdAndStatusOrderByOpenedAtDesc(playerId, PackStatus.OPENED))
                    .thenReturn(List.of(opened));
            when(cardCacheService.findCardById("id-0")).thenReturn(Optional.of(c1));

            List<PackHistoryEntryDto> history = packService.getHistory(playerId);

            assertThat(history).hasSize(1);
            assertThat(history.get(0).cardsObtained()).containsExactly(c1);
        }

        @Test
        @DisplayName("returns empty list when no opened packs exist")
        void returnsEmptyListWhenNoHistory() {
            UUID playerId = UUID.randomUUID();
            when(packRepository.findByPlayerIdAndStatusOrderByOpenedAtDesc(playerId, PackStatus.OPENED))
                    .thenReturn(List.of());

            assertThat(packService.getHistory(playerId)).isEmpty();
        }
    }
}
