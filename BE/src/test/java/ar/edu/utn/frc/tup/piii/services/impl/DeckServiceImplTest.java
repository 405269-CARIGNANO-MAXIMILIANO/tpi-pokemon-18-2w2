package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.deck.CreateDeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.deck.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.deck.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.dtos.deck.UpdateDeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.deck.ValidationIssue;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.exception.CardNotFoundException;
import ar.edu.utn.frc.tup.piii.exception.DeckNameAlreadyExistsException;
import ar.edu.utn.frc.tup.piii.exception.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.exception.MaxDecksReachedException;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import ar.edu.utn.frc.tup.piii.validators.DeckValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DeckServiceImpl}.
 *
 * <p>All dependencies are mocked except {@link ObjectMapper}, which is used
 * as a {@link Spy} to perform real JSON serialization/deserialization.
 * Tests follow the Given-When-Then pattern.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DeckServiceImpl")
class DeckServiceImplTest {

    @Mock
    private DeckRepository deckRepository;

    @Mock
    private CardCacheService cardCacheService;

    @Mock
    private DeckValidator deckValidator;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private DeckServiceImpl deckService;

    // ── getDecksForPlayer ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("getDecksForPlayer")
    class GetDecksForPlayer {

        @Test
        @DisplayName("should return all decks for the given player")
        void shouldReturnAllDecksForPlayer() {
            // Given
            UUID playerId = UUID.randomUUID();
            DeckEntity deck1 = buildDeckEntity(UUID.randomUUID(), playerId, "Deck A", true);
            DeckEntity deck2 = buildDeckEntity(UUID.randomUUID(), playerId, "Deck B", false);
            when(deckRepository.findByPlayerIdOrderByCreatedAtDesc(playerId))
                    .thenReturn(List.of(deck1, deck2));

            // When
            List<DeckResponseDto> result = deckService.getDecksForPlayer(playerId);

            // Then
            assertThat(result).hasSize(2);
            assertThat(result).extracting(DeckResponseDto::getName)
                    .containsExactly("Deck A", "Deck B");
        }

        @Test
        @DisplayName("should return empty list when player has no decks")
        void shouldReturnEmptyListWhenPlayerHasNoDecks() {
            // Given
            UUID playerId = UUID.randomUUID();
            when(deckRepository.findByPlayerIdOrderByCreatedAtDesc(playerId))
                    .thenReturn(Collections.emptyList());

            // When
            List<DeckResponseDto> result = deckService.getDecksForPlayer(playerId);

            // Then
            assertThat(result).isEmpty();
        }
    }

    // ── getDeck ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getDeck")
    class GetDeck {

        @Test
        @DisplayName("should return the deck when it exists and belongs to the player")
        void shouldReturnDeckWhenFoundAndOwned() {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            DeckEntity entity = buildDeckEntity(deckId, playerId, "My Deck", true);
            when(deckRepository.findByIdAndPlayerId(deckId, playerId))
                    .thenReturn(Optional.of(entity));

            // When
            DeckResponseDto result = deckService.getDeck(deckId, playerId);

            // Then
            assertThat(result.getId()).isEqualTo(deckId);
            assertThat(result.getName()).isEqualTo("My Deck");
            assertThat(result.isValid()).isTrue();
        }

        @Test
        @DisplayName("should throw DeckNotFoundException when deck does not belong to the player")
        void shouldThrowDeckNotFoundWhenDeckBelongsToAnotherPlayer() {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            when(deckRepository.findByIdAndPlayerId(deckId, playerId))
                    .thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> deckService.getDeck(deckId, playerId))
                    .isInstanceOf(DeckNotFoundException.class);
        }
    }

    // ── createDeck ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("createDeck")
    class CreateDeck {

        @Test
        @DisplayName("should create and return a valid deck when all rules pass")
        void shouldCreateDeckSuccessfullyWhenValid() {
            // Given
            UUID playerId = UUID.randomUUID();
            List<String> cardIds = buildCardIdList(60);
            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("Champion Deck")
                    .cardIds(cardIds)
                    .build();

            when(deckRepository.countByPlayerId(playerId)).thenReturn(0L);
            when(deckValidator.validateMaxDecks(0)).thenReturn(true);
            when(deckRepository.existsByPlayerIdAndNameIgnoreCase(playerId, "Champion Deck"))
                    .thenReturn(false);
            when(cardCacheService.findCardById(anyString()))
                    .thenReturn(Optional.of(basicPokemonCard("xy1-1", "Bulbasaur")));
            when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.ok());

            DeckEntity savedEntity = buildDeckEntity(UUID.randomUUID(), playerId, "Champion Deck", true);
            when(deckRepository.save(any())).thenReturn(savedEntity);

            // When
            DeckResponseDto result = deckService.createDeck(playerId, request);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getName()).isEqualTo("Champion Deck");
            assertThat(result.isValid()).isTrue();
            verify(deckRepository).save(any());
        }

        @Test
        @DisplayName("should persist deck with valid=false when validation fails")
        void shouldPersistDeckWithInvalidFlagWhenValidationFails() {
            // Given
            UUID playerId = UUID.randomUUID();
            List<String> cardIds = buildCardIdList(30);
            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("Work In Progress")
                    .cardIds(cardIds)
                    .build();

            ValidationIssue issue = ValidationIssue.builder()
                    .code("INVALID_DECK_SIZE").message("Not 60 cards").build();

            when(deckRepository.countByPlayerId(playerId)).thenReturn(0L);
            when(deckValidator.validateMaxDecks(0)).thenReturn(true);
            when(deckRepository.existsByPlayerIdAndNameIgnoreCase(playerId, "Work In Progress"))
                    .thenReturn(false);
            when(cardCacheService.findCardById(anyString()))
                    .thenReturn(Optional.of(basicPokemonCard("xy1-1", "Bulbasaur")));
            when(deckValidator.isValidDeck(any()))
                    .thenReturn(DeckValidationResult.failure(List.of(issue)));

            DeckEntity savedEntity = buildDeckEntity(UUID.randomUUID(), playerId, "Work In Progress", false);
            when(deckRepository.save(any())).thenReturn(savedEntity);

            // When
            DeckResponseDto result = deckService.createDeck(playerId, request);

            // Then — deck was saved despite being invalid
            assertThat(result.isValid()).isFalse();
            assertThat(result.getIssues()).hasSize(1);
            verify(deckRepository).save(any());
        }

        @Test
        @DisplayName("should throw MaxDecksReachedException when player already has 25 decks")
        void shouldThrowMaxDecksReachedWhenPlayerHas25Decks() {
            // Given
            UUID playerId = UUID.randomUUID();
            when(deckRepository.countByPlayerId(playerId)).thenReturn(25L);
            when(deckValidator.validateMaxDecks(25)).thenReturn(false);

            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("Overflow Deck").cardIds(List.of()).build();

            // When / Then
            assertThatThrownBy(() -> deckService.createDeck(playerId, request))
                    .isInstanceOf(MaxDecksReachedException.class);

            verify(deckRepository, never()).save(any());
        }

        @Test
        @DisplayName("should throw DeckNameAlreadyExistsException when player already has a deck with that name")
        void shouldThrowDeckNameAlreadyExistsWhenNameIsDuplicated() {
            // Given
            UUID playerId = UUID.randomUUID();
            when(deckRepository.countByPlayerId(playerId)).thenReturn(5L);
            when(deckValidator.validateMaxDecks(5)).thenReturn(true);
            when(deckRepository.existsByPlayerIdAndNameIgnoreCase(playerId, "Existing Deck"))
                    .thenReturn(true);

            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("Existing Deck").cardIds(List.of()).build();

            // When / Then
            assertThatThrownBy(() -> deckService.createDeck(playerId, request))
                    .isInstanceOf(DeckNameAlreadyExistsException.class);

            verify(deckRepository, never()).save(any());
        }

        @Test
        @DisplayName("should throw CardNotFoundException when a card ID is not found in cache")
        void shouldThrowCardNotFoundWhenCardIdNotInCache() {
            // Given
            UUID playerId = UUID.randomUUID();
            when(deckRepository.countByPlayerId(playerId)).thenReturn(0L);
            when(deckValidator.validateMaxDecks(0)).thenReturn(true);
            when(deckRepository.existsByPlayerIdAndNameIgnoreCase(any(), anyString()))
                    .thenReturn(false);
            when(cardCacheService.findCardById(eq("unknown-card"))).thenReturn(Optional.empty());

            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("Bad Deck").cardIds(List.of("unknown-card")).build();

            // When / Then
            assertThatThrownBy(() -> deckService.createDeck(playerId, request))
                    .isInstanceOf(CardNotFoundException.class);

            verify(deckRepository, never()).save(any());
        }

        @Test
        @DisplayName("should invoke DeckValidator before persisting the deck")
        void shouldInvokeDeckValidatorBeforePersisting() {
            // Given
            UUID playerId = UUID.randomUUID();
            List<String> cardIds = buildCardIdList(60);
            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("Validated Deck").cardIds(cardIds).build();

            when(deckRepository.countByPlayerId(playerId)).thenReturn(0L);
            when(deckValidator.validateMaxDecks(0)).thenReturn(true);
            when(deckRepository.existsByPlayerIdAndNameIgnoreCase(any(), anyString()))
                    .thenReturn(false);
            when(cardCacheService.findCardById(anyString()))
                    .thenReturn(Optional.of(basicPokemonCard("xy1-1", "Bulbasaur")));
            when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.ok());

            DeckEntity savedEntity = buildDeckEntity(UUID.randomUUID(), playerId, "Validated Deck", true);
            when(deckRepository.save(any())).thenReturn(savedEntity);

            // When
            deckService.createDeck(playerId, request);

            // Then
            verify(deckValidator).isValidDeck(any());
        }
    }

    // ── updateDeck ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateDeck")
    class UpdateDeck {

        @Test
        @DisplayName("should update deck successfully when ownership and validation pass")
        void shouldUpdateDeckSuccessfully() {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            DeckEntity existing = buildDeckEntity(deckId, playerId, "Old Name", false);

            when(deckRepository.findByIdAndPlayerId(deckId, playerId))
                    .thenReturn(Optional.of(existing));
            when(deckRepository.existsByPlayerIdAndNameIgnoreCase(playerId, "New Name"))
                    .thenReturn(false);
            when(cardCacheService.findCardById(anyString()))
                    .thenReturn(Optional.of(basicPokemonCard("xy1-1", "Bulbasaur")));
            when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.ok());

            DeckEntity updatedEntity = buildDeckEntity(deckId, playerId, "New Name", true);
            when(deckRepository.save(any())).thenReturn(updatedEntity);

            UpdateDeckRequestDto request = UpdateDeckRequestDto.builder()
                    .name("New Name").cardIds(buildCardIdList(60)).build();

            // When
            DeckResponseDto result = deckService.updateDeck(deckId, playerId, request);

            // Then
            assertThat(result.getName()).isEqualTo("New Name");
            assertThat(result.isValid()).isTrue();
            verify(deckValidator).isValidDeck(any());
        }

        @Test
        @DisplayName("should throw DeckNotFoundException when deck does not belong to the player")
        void shouldThrowDeckNotFoundWhenUpdatingUnownedDeck() {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            when(deckRepository.findByIdAndPlayerId(deckId, playerId))
                    .thenReturn(Optional.empty());

            UpdateDeckRequestDto request = UpdateDeckRequestDto.builder()
                    .name("New Name").cardIds(List.of()).build();

            // When / Then
            assertThatThrownBy(() -> deckService.updateDeck(deckId, playerId, request))
                    .isInstanceOf(DeckNotFoundException.class);
        }

        @Test
        @DisplayName("should throw DeckNameAlreadyExistsException when new name is already taken")
        void shouldThrowDeckNameConflictWhenNewNameIsTaken() {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            DeckEntity existing = buildDeckEntity(deckId, playerId, "Old Name", true);

            when(deckRepository.findByIdAndPlayerId(deckId, playerId))
                    .thenReturn(Optional.of(existing));
            when(deckRepository.existsByPlayerIdAndNameIgnoreCase(playerId, "Taken Name"))
                    .thenReturn(true);

            UpdateDeckRequestDto request = UpdateDeckRequestDto.builder()
                    .name("Taken Name").cardIds(List.of()).build();

            // When / Then
            assertThatThrownBy(() -> deckService.updateDeck(deckId, playerId, request))
                    .isInstanceOf(DeckNameAlreadyExistsException.class);
        }

        @Test
        @DisplayName("should not check for name conflict when the name is unchanged")
        void shouldNotCheckNameConflictWhenNameIsUnchanged() {
            // Given — name stays the same (case-insensitive)
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            DeckEntity existing = buildDeckEntity(deckId, playerId, "Same Name", true);

            when(deckRepository.findByIdAndPlayerId(deckId, playerId))
                    .thenReturn(Optional.of(existing));
            when(cardCacheService.findCardById(anyString()))
                    .thenReturn(Optional.of(basicPokemonCard("xy1-1", "Bulbasaur")));
            when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.ok());

            DeckEntity savedEntity = buildDeckEntity(deckId, playerId, "Same Name", true);
            when(deckRepository.save(any())).thenReturn(savedEntity);

            UpdateDeckRequestDto request = UpdateDeckRequestDto.builder()
                    .name("Same Name").cardIds(buildCardIdList(60)).build();

            // When
            deckService.updateDeck(deckId, playerId, request);

            // Then — the name-conflict check must NOT have been invoked
            verify(deckRepository, never())
                    .existsByPlayerIdAndNameIgnoreCase(eq(playerId), anyString());
        }
    }

    // ── deleteDeck ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("deleteDeck")
    class DeleteDeck {

        @Test
        @DisplayName("should delete deck when it exists and belongs to the player")
        void shouldDeleteDeckSuccessfully() {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            DeckEntity entity = buildDeckEntity(deckId, playerId, "To Delete", true);
            when(deckRepository.findByIdAndPlayerId(deckId, playerId))
                    .thenReturn(Optional.of(entity));

            // When
            deckService.deleteDeck(deckId, playerId);

            // Then
            verify(deckRepository).delete(entity);
        }

        @Test
        @DisplayName("should throw DeckNotFoundException when deck does not belong to the player")
        void shouldThrowDeckNotFoundWhenDeletingUnownedDeck() {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            when(deckRepository.findByIdAndPlayerId(deckId, playerId))
                    .thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> deckService.deleteDeck(deckId, playerId))
                    .isInstanceOf(DeckNotFoundException.class);

            verify(deckRepository, never()).delete(any());
        }
    }

    // ── countEnergyTypes (via createDeck) ────────────────────────────────────

    @Nested
    @DisplayName("countEnergyTypes")
    class CountEnergyTypes {

        @Test
        @DisplayName("should return 0 when deck has no Energy-supertype cards")
        void shouldReturnZeroWhenNoEnergyCards() {
            UUID playerId = UUID.randomUUID();
            List<String> cardIds = buildCardIdList(60);
            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("Pure Pokemon Deck").cardIds(cardIds).build();

            when(deckRepository.countByPlayerId(playerId)).thenReturn(0L);
            when(deckValidator.validateMaxDecks(0)).thenReturn(true);
            when(deckRepository.existsByPlayerIdAndNameIgnoreCase(any(), anyString())).thenReturn(false);
            when(cardCacheService.findCardById(anyString()))
                    .thenReturn(Optional.of(basicPokemonCard("xy1-1", "Bulbasaur")));
            when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.ok());

            DeckEntity saved = buildDeckEntity(UUID.randomUUID(), playerId, "Pure Pokemon Deck", true);
            saved = DeckEntity.builder()
                    .id(UUID.randomUUID()).playerId(playerId).name("Pure Pokemon Deck")
                    .cards(cardIds).cardCount(60).energyTypeCount(0).isValid(true)
                    .createdAt(java.time.LocalDateTime.now()).updatedAt(java.time.LocalDateTime.now())
                    .build();
            when(deckRepository.save(any())).thenReturn(saved);

            DeckResponseDto result = deckService.createDeck(playerId, request);

            assertThat(result.getEnergyTypeCount()).isEqualTo(0);
        }

        @Test
        @DisplayName("should count distinct energy types — duplicates counted once")
        void shouldCountDistinctEnergyTypes() {
            UUID playerId = UUID.randomUUID();

            CardResponseDto fireEnergy = new CardResponseDto(
                    "xy1-e1", "Fire Energy", "Energy", List.of("Basic"),
                    null, List.of("Fire"), null,
                    List.of(), List.of(), List.of(), List.of(), List.of(), "Common", null);
            CardResponseDto anotherFireEnergy = new CardResponseDto(
                    "xy1-e2", "Fire Energy 2", "Energy", List.of("Basic"),
                    null, List.of("Fire"), null,
                    List.of(), List.of(), List.of(), List.of(), List.of(), "Common", null);
            CardResponseDto waterEnergy = new CardResponseDto(
                    "xy1-e3", "Water Energy", "Energy", List.of("Basic"),
                    null, List.of("Water"), null,
                    List.of(), List.of(), List.of(), List.of(), List.of(), "Common", null);

            List<String> cardIds = List.of("xy1-e1", "xy1-e2", "xy1-e3");
            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("Energy Deck").cardIds(cardIds).build();

            when(deckRepository.countByPlayerId(playerId)).thenReturn(0L);
            when(deckValidator.validateMaxDecks(0)).thenReturn(true);
            when(deckRepository.existsByPlayerIdAndNameIgnoreCase(any(), anyString())).thenReturn(false);
            when(cardCacheService.findCardById("xy1-e1")).thenReturn(Optional.of(fireEnergy));
            when(cardCacheService.findCardById("xy1-e2")).thenReturn(Optional.of(anotherFireEnergy));
            when(cardCacheService.findCardById("xy1-e3")).thenReturn(Optional.of(waterEnergy));
            when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.ok());

            DeckEntity saved = DeckEntity.builder()
                    .id(UUID.randomUUID()).playerId(playerId).name("Energy Deck")
                    .cards(cardIds).cardCount(3).energyTypeCount(2).isValid(true)
                    .createdAt(java.time.LocalDateTime.now()).updatedAt(java.time.LocalDateTime.now())
                    .build();
            when(deckRepository.save(any())).thenReturn(saved);

            DeckResponseDto result = deckService.createDeck(playerId, request);

            assertThat(result.getEnergyTypeCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("should handle Energy cards with null types list gracefully")
        void shouldHandleEnergyCardWithNullTypes() {
            UUID playerId = UUID.randomUUID();

            CardResponseDto nullTypesEnergy = new CardResponseDto(
                    "xy1-e1", "Colorless Energy", "Energy", List.of("Basic"),
                    null, null, null,
                    List.of(), List.of(), List.of(), List.of(), List.of(), "Common", null);

            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("Colorless Deck").cardIds(List.of("xy1-e1")).build();

            when(deckRepository.countByPlayerId(playerId)).thenReturn(0L);
            when(deckValidator.validateMaxDecks(0)).thenReturn(true);
            when(deckRepository.existsByPlayerIdAndNameIgnoreCase(any(), anyString())).thenReturn(false);
            when(cardCacheService.findCardById("xy1-e1")).thenReturn(Optional.of(nullTypesEnergy));
            when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.ok());

            DeckEntity saved = buildDeckEntity(UUID.randomUUID(), playerId, "Colorless Deck", true);
            when(deckRepository.save(any())).thenReturn(saved);

            org.junit.jupiter.api.Assertions.assertDoesNotThrow(
                    () -> deckService.createDeck(playerId, request));
        }
    }

    // ── Test fixtures ─────────────────────────────────────────────────────────

    private DeckEntity buildDeckEntity(UUID id, UUID playerId, String name, boolean valid) {
        return DeckEntity.builder()
                .id(id)
                .playerId(playerId)
                .name(name)
                .cards(List.of("xy1-1", "xy1-2"))
                .cardCount(60)
                .energyTypeCount(1)
                .isValid(valid)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private CardResponseDto basicPokemonCard(String id, String name) {
        return new CardResponseDto(
                id, name, "Pokémon", List.of("Basic"),
                "60", List.of("Grass"), null,
                List.of(), List.of(), List.of(), List.of(),
                List.of("Colorless"), "Common", null
        );
    }

    private List<String> buildCardIdList(int size) {
        return java.util.stream.IntStream.range(0, size)
                .mapToObj(i -> "xy1-" + (i + 1))
                .toList();
    }
}
