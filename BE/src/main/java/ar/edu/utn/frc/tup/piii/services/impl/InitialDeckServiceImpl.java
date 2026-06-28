package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.deck.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCollectionRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import ar.edu.utn.frc.tup.piii.services.InitialDeckService;
import ar.edu.utn.frc.tup.piii.validators.DeckValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InitialDeckServiceImpl implements InitialDeckService {

    private final CardCacheService cardCacheService;
    private final PlayerCollectionRepository collectionRepository;
    private final DeckRepository deckRepository;
    private final DeckValidator deckValidator;

    private record CardEntry(String name, String supertype, String energyType, int quantity) {}

    private static final List<CardEntry> DECK_DEFINITION = List.of(
        // Pokémon - 18
        new CardEntry("Fennekin",          "Pokémon", "Fire",  3),
        new CardEntry("Braixen",           "Pokémon", "Fire",  2),
        new CardEntry("Delphox",           "Pokémon", "Fire",  1),
        new CardEntry("Froakie",           "Pokémon", "Water", 3),
        new CardEntry("Frogadier",         "Pokémon", "Water", 2),
        new CardEntry("Blastoise",         "Pokémon", "Water", 1),
        new CardEntry("Lapras",            "Pokémon", "Water", 2),
        new CardEntry("Slugma",            "Pokémon", "Fire",  2),
        new CardEntry("Magcargo",          "Pokémon", "Fire",  2),
        // Trainers - 16
        new CardEntry("Tierno",            "Trainer", null,    3),
        new CardEntry("Professor Sycamore","Trainer", null,    2),
        new CardEntry("Pokémon Fan Club",  "Trainer", null,    2),
        new CardEntry("Roller Skates",     "Trainer", null,    4),
        new CardEntry("Potion",            "Trainer", null,    3),
        new CardEntry("Professor's Letter","Trainer", null,    2),
        // Energy - 26
        new CardEntry("Water Energy",      "Energy",  "Water", 14),
        new CardEntry("Fire Energy",       "Energy",  "Fire",  12)
    );

    @Override
    @Transactional
    public void assignInitialDeck(UUID playerId) {
        List<String> cardIds = armarMazo();
        optimizar(cardIds, playerId);
    }

    List<String> armarMazo() {
        List<String> cardIds = new ArrayList<>();

        for (CardEntry entry : DECK_DEFINITION) {
            List<CardResponseDto> results = cardCacheService.searchCards(
                entry.name(), entry.supertype(), null, entry.energyType(), 0, 20
            );

            // exact name match (case-insensitive) to avoid matching e.g. "Blastoise-EX"
            CardResponseDto match = results.stream()
                .filter(c -> c.name().equalsIgnoreCase(entry.name()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                    "Initial deck card not found in cache: " + entry.name()));

            for (int i = 0; i < entry.quantity(); i++) {
                cardIds.add(match.id());
            }
        }

        log.info("armarMazo: built initial deck with {} card entries ({} distinct)",
            cardIds.size(), cardIds.stream().distinct().count());
        return cardIds;
    }

    void optimizar(List<String> cardIds, UUID playerId) {
        List<CardResponseDto> cards = cardIds.stream()
            .map(id -> cardCacheService.findCardById(id)
                .orElseThrow(() -> new IllegalStateException("Card not found in cache: " + id)))
            .toList();

        DeckValidationResult validation = deckValidator.isValidDeck(cards);
        if (!validation.isValid()) {
            log.error("Initial deck failed validation: {}", validation.getIssues());
            throw new IllegalStateException("Initial deck is invalid: " + validation.getIssues());
        }

        // add distinct cards to player collection
        Map<String, Long> countsByCardId = cardIds.stream()
            .collect(Collectors.groupingBy(id -> id, Collectors.counting()));

        countsByCardId.forEach((cardId, count) ->
            collectionRepository.findByPlayerIdAndCardId(playerId, cardId)
                .ifPresentOrElse(
                    entry -> {
                        entry.setQuantity(entry.getQuantity() + count.intValue());
                        collectionRepository.save(entry);
                    },
                    () -> collectionRepository.save(
                        PlayerCollectionEntity.builder()
                            .playerId(playerId)
                            .cardId(cardId)
                            .quantity(count.intValue())
                            .build()
                    )
                )
        );

        int energyTypeCount = (int) cards.stream()
            .filter(c -> "Energy".equalsIgnoreCase(c.supertype()))
            .flatMap(c -> c.types() != null ? c.types().stream() : java.util.stream.Stream.empty())
            .map(String::toLowerCase)
            .distinct()
            .count();

        deckRepository.save(DeckEntity.builder()
            .playerId(playerId)
            .name("initial_deck")
            .cards(cardIds)
            .cardCount(cardIds.size())
            .energyTypeCount(energyTypeCount)
            .isValid(true)
            .build());

        log.info("optimizar: initial deck assigned to player {}", playerId);
    }
}
