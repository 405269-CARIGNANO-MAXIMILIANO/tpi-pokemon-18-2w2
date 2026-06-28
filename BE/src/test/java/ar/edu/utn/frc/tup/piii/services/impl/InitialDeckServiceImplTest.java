package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.deck.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.dtos.deck.ValidationIssue;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCollectionRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import ar.edu.utn.frc.tup.piii.validators.DeckValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InitialDeckServiceImplTest {

    @Mock CardCacheService cardCacheService;
    @Mock PlayerCollectionRepository collectionRepository;
    @Mock DeckRepository deckRepository;
    @Mock DeckValidator deckValidator;

    @InjectMocks InitialDeckServiceImpl service;

    // ── helpers ───────────────────────────────────────────────────────────────

    private CardResponseDto card(String id, String name, String supertype,
                                 List<String> subtypes, List<String> types) {
        return new CardResponseDto(id, name, supertype, subtypes, null, types,
                null, null, null, null, null, null, null, null);
    }

    /** Stubs searchCards to return a card whose name exactly matches the first argument. */
    private void stubSearchCardsAllFound() {
        when(cardCacheService.searchCards(anyString(), anyString(), isNull(), any(), anyInt(), anyInt()))
                .thenAnswer(inv -> {
                    String name = inv.getArgument(0);
                    return List.of(card("id-" + name, name, "Pokémon", List.of("Basic"), List.of("Fire")));
                });
    }

    /** Stubs findCardById to always return a generic Pokémon card with the given id. */
    private void stubFindCardByIdAll() {
        when(cardCacheService.findCardById(anyString()))
                .thenAnswer(inv -> Optional.of(
                        card(inv.getArgument(0), "SomeCard", "Pokémon", List.of("Basic"), List.of("Fire"))));
    }

    // ── armarMazo ─────────────────────────────────────────────────────────────

    @Test
    void armarMazo_allCardsFound_returnsExactly60Ids() {
        stubSearchCardsAllFound();

        List<String> ids = service.armarMazo();

        assertThat(ids).hasSize(60);
    }

    @Test
    void armarMazo_distinctIdsMatchDeckDefinition() {
        stubSearchCardsAllFound();

        List<String> ids = service.armarMazo();

        // 17 distinct card entries in DECK_DEFINITION → 17 distinct id prefixes
        long distinctCount = ids.stream().distinct().count();
        assertThat(distinctCount).isEqualTo(17);
    }

    @Test
    void armarMazo_cardNotFound_throwsWithCardName() {
        // Fennekin is the first entry — returning empty triggers immediate throw
        when(cardCacheService.searchCards(eq("Fennekin"), anyString(), isNull(), any(), anyInt(), anyInt()))
                .thenReturn(List.of());

        assertThatThrownBy(() -> service.armarMazo())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Fennekin");
    }

    @Test
    void armarMazo_partialNameMatchIsIgnored_throwsWhenExactNameMissing() {
        // searchCards returns "Froakie-EX" when asked for "Froakie" → exact filter rejects it
        when(cardCacheService.searchCards(anyString(), anyString(), isNull(), any(), anyInt(), anyInt()))
                .thenAnswer(inv -> {
                    String name = inv.getArgument(0);
                    if ("Froakie".equals(name)) {
                        return List.of(card("xy1-99", "Froakie-EX", "Pokémon", List.of("Basic"), List.of("Water")));
                    }
                    return List.of(card("id-" + name, name, "Pokémon", List.of("Basic"), List.of("Fire")));
                });

        assertThatThrownBy(() -> service.armarMazo())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Froakie");
    }

    // ── optimizar ─────────────────────────────────────────────────────────────

    @Test
    void optimizar_newCard_savesCollectionEntryWithQuantity() {
        UUID playerId = UUID.randomUUID();
        CardResponseDto fennekin = card("xy1-11", "Fennekin", "Pokémon", List.of("Basic"), List.of("Fire"));

        when(cardCacheService.findCardById("xy1-11")).thenReturn(Optional.of(fennekin));
        when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.ok());
        when(collectionRepository.findByPlayerIdAndCardId(playerId, "xy1-11")).thenReturn(Optional.empty());

        service.optimizar(List.of("xy1-11"), playerId);

        verify(collectionRepository).save(argThat(e ->
                "xy1-11".equals(e.getCardId()) && e.getQuantity() == 1));
        verify(deckRepository).save(any(DeckEntity.class));
    }

    @Test
    void optimizar_existingCard_incrementsQuantity() {
        UUID playerId = UUID.randomUUID();
        CardResponseDto fennekin = card("xy1-11", "Fennekin", "Pokémon", List.of("Basic"), List.of("Fire"));
        PlayerCollectionEntity existing = PlayerCollectionEntity.builder()
                .playerId(playerId).cardId("xy1-11").quantity(2).build();

        when(cardCacheService.findCardById("xy1-11")).thenReturn(Optional.of(fennekin));
        when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.ok());
        when(collectionRepository.findByPlayerIdAndCardId(playerId, "xy1-11")).thenReturn(Optional.of(existing));

        // Pass 3 copies of the same card → quantity should become 2 + 3 = 5
        service.optimizar(List.of("xy1-11", "xy1-11", "xy1-11"), playerId);

        assertThat(existing.getQuantity()).isEqualTo(5);
        verify(collectionRepository).save(existing);
    }

    @Test
    void optimizar_invalidDeck_throwsAndSkipsPersistence() {
        UUID playerId = UUID.randomUUID();
        CardResponseDto fennekin = card("xy1-11", "Fennekin", "Pokémon", List.of("Basic"), List.of("Fire"));
        ValidationIssue issue = ValidationIssue.builder()
                .code("INVALID_DECK_SIZE").message("wrong size").build();

        when(cardCacheService.findCardById("xy1-11")).thenReturn(Optional.of(fennekin));
        when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.failure(List.of(issue)));

        assertThatThrownBy(() -> service.optimizar(List.of("xy1-11"), playerId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Initial deck is invalid");

        verify(collectionRepository, never()).save(any());
        verify(deckRepository, never()).save(any());
    }

    @Test
    void optimizar_cardNotFoundById_throws() {
        UUID playerId = UUID.randomUUID();
        when(cardCacheService.findCardById("bad-id")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.optimizar(List.of("bad-id"), playerId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("bad-id");
    }

    @Test
    void optimizar_savedDeckHasCorrectMetadata() {
        UUID playerId = UUID.randomUUID();
        CardResponseDto energy = card("xy1-E1", "Fire Energy", "Energy", List.of("Basic Energy"), List.of("Fire"));

        when(cardCacheService.findCardById("xy1-E1")).thenReturn(Optional.of(energy));
        when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.ok());
        when(collectionRepository.findByPlayerIdAndCardId(any(), any())).thenReturn(Optional.empty());

        service.optimizar(List.of("xy1-E1"), playerId);

        verify(deckRepository).save(argThat(d ->
                "initial_deck".equals(d.getName())
                && d.getPlayerId().equals(playerId)
                && d.getCardCount() == 1
                && d.isValid()));
    }

    // ── assignInitialDeck ─────────────────────────────────────────────────────

    @Test
    void assignInitialDeck_orchestratesArmarMazoAndOptimizar() {
        UUID playerId = UUID.randomUUID();
        stubSearchCardsAllFound();
        stubFindCardByIdAll();
        when(deckValidator.isValidDeck(any())).thenReturn(DeckValidationResult.ok());
        when(collectionRepository.findByPlayerIdAndCardId(any(), any())).thenReturn(Optional.empty());

        service.assignInitialDeck(playerId);

        // Verify the full pipeline completed: 17 distinct cards added to collection, deck saved
        verify(collectionRepository, times(17)).save(any(PlayerCollectionEntity.class));
        verify(deckRepository).save(argThat(d ->
                "initial_deck".equals(d.getName()) && d.getCardCount() == 60));
    }
}
