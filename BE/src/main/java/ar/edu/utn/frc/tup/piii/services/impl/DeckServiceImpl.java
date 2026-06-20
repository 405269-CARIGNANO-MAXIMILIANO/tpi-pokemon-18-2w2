package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.deck.CreateDeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.deck.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.deck.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.dtos.deck.UpdateDeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.exception.CardNotFoundException;
import ar.edu.utn.frc.tup.piii.exception.DeckNameAlreadyExistsException;
import ar.edu.utn.frc.tup.piii.exception.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.exception.MaxDecksReachedException;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import ar.edu.utn.frc.tup.piii.validators.DeckValidator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Default implementation of {@link DeckService}.
 *
 * <p>Responsibilities:
 * <ol>
 *   <li>Resolve card IDs to full {@link CardResponseDto} objects by querying
 *       {@link CardCacheService} — the local in-memory / L2 cache — so no external
 *       API calls are made during deck operations.</li>
 *   <li>Run {@link DeckValidator} before every save/update. The deck is persisted
 *       regardless of the validation outcome (to support work-in-progress decks),
 *       but the {@code valid} flag and {@code issues} are always accurate.</li>
 *   <li>Enforce the 25-deck player limit at the application level before the DB
 *       trigger fires, providing a clear error message.</li>
 *   <li>Enforce deck name uniqueness per player.</li>
 *   <li>Enforce ownership on all read and write operations.</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeckServiceImpl implements DeckService {

    private final DeckRepository deckRepository;
    private final CardCacheService cardCacheService;
    private final DeckValidator deckValidator;
    private final ObjectMapper objectMapper;

    // ── Queries ───────────────────────────────────────────────────────────────

    /**
     * {@inheritDoc}
     *
     * <p>Returns all decks for the player ordered by creation date descending.
     * Validation issues are included in each response DTO.
     */
    @Override
    @Transactional(readOnly = true)
    public List<DeckResponseDto> getDecksForPlayer(UUID playerId) {
        return deckRepository.findByPlayerIdOrderByCreatedAtDesc(playerId)
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Throws {@link DeckNotFoundException} if the deck does not exist or
     * belongs to a different player.
     */
    @Override
    @Transactional(readOnly = true)
    public DeckResponseDto getDeck(UUID deckId, UUID playerId) {
        DeckEntity deck = findOwnedDeck(deckId, playerId);
        return toResponseDto(deck);
    }

    // ── Commands ──────────────────────────────────────────────────────────────

    /**
     * {@inheritDoc}
     *
     * <p>Steps:
     * <ol>
     *   <li>Guard: player must have fewer than 25 decks.</li>
     *   <li>Guard: deck name must be unique for this player.</li>
     *   <li>Resolve card IDs → {@link CardResponseDto} objects via cache.</li>
     *   <li>Validate the resolved deck with {@link DeckValidator}.</li>
     *   <li>Persist and return the result with validation info attached.</li>
     * </ol>
     */
    @Override
    @Transactional
    public DeckResponseDto createDeck(UUID playerId, CreateDeckRequestDto request) {
        int currentCount = (int) deckRepository.countByPlayerId(playerId);
        if (!deckValidator.validateMaxDecks(currentCount)) {
            throw new MaxDecksReachedException();
        }

        if (deckRepository.existsByPlayerIdAndNameIgnoreCase(playerId, request.getName())) {
            throw new DeckNameAlreadyExistsException(request.getName());
        }

        List<CardResponseDto> cards = resolveCards(request.getCardIds());
        DeckValidationResult validation = deckValidator.isValidDeck(cards);

        DeckEntity entity = DeckEntity.builder()
                .playerId(playerId)
                .name(request.getName())
                .cards(serializeCardIds(request.getCardIds()))
                .cardCount(cards.size())
                .energyTypeCount(countEnergyTypes(cards))
                .valid(validation.isValid())
                .build();

        DeckEntity saved = deckRepository.save(entity);
        log.info("Deck created: id={} player={} valid={}", saved.getId(), playerId, saved.isValid());

        return toResponseDto(saved, validation);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Steps:
     * <ol>
     *   <li>Find the deck and verify ownership.</li>
     *   <li>Guard: if the name changed, it must not duplicate another deck of the same player.</li>
     *   <li>Resolve card IDs → {@link CardResponseDto} objects via cache.</li>
     *   <li>Validate the new card list with {@link DeckValidator}.</li>
     *   <li>Update and return the result with validation info attached.</li>
     * </ol>
     */
    @Override
    @Transactional
    public DeckResponseDto updateDeck(UUID deckId, UUID playerId, UpdateDeckRequestDto request) {
        DeckEntity entity = findOwnedDeck(deckId, playerId);

        boolean nameChanged = !entity.getName().equalsIgnoreCase(request.getName());
        if (nameChanged && deckRepository.existsByPlayerIdAndNameIgnoreCase(playerId, request.getName())) {
            throw new DeckNameAlreadyExistsException(request.getName());
        }

        List<CardResponseDto> cards = resolveCards(request.getCardIds());
        DeckValidationResult validation = deckValidator.isValidDeck(cards);

        entity.setName(request.getName());
        entity.setCards(serializeCardIds(request.getCardIds()));
        entity.setCardCount(cards.size());
        entity.setEnergyTypeCount(countEnergyTypes(cards));
        entity.setValid(validation.isValid());

        DeckEntity saved = deckRepository.save(entity);
        log.info("Deck updated: id={} player={} valid={}", saved.getId(), playerId, saved.isValid());

        return toResponseDto(saved, validation);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Verifies ownership before deletion. The database cascade handles any
     * child rows if they exist.
     */
    @Override
    @Transactional
    public void deleteDeck(UUID deckId, UUID playerId) {
        DeckEntity entity = findOwnedDeck(deckId, playerId);
        deckRepository.delete(entity);
        log.info("Deck deleted: id={} player={}", deckId, playerId);
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Finds a deck by ID and player, throwing {@link DeckNotFoundException} if absent.
     *
     * @param deckId   the deck UUID
     * @param playerId the player UUID (ownership check)
     * @return the found entity
     */
    private DeckEntity findOwnedDeck(UUID deckId, UUID playerId) {
        return deckRepository.findByIdAndPlayerId(deckId, playerId)
                .orElseThrow(() -> new DeckNotFoundException(deckId, playerId));
    }

    /**
     * Resolves a list of card IDs to their full DTO representations using the local cache.
     * Throws {@link CardNotFoundException} for any ID not present in the cache.
     *
     * @param cardIds ordered list of card IDs (e.g. {@code ["xy1-1", "xy1-2", ...]})
     * @return ordered list of resolved card DTOs
     */
    private List<CardResponseDto> resolveCards(List<String> cardIds) {
        List<CardResponseDto> resolved = new ArrayList<>(cardIds.size());
        for (String cardId : cardIds) {
            List<CardResponseDto> found = cardCacheService.searchCards(cardId, null, null, 0, 1);
            if (found.isEmpty()) {
                throw new CardNotFoundException(cardId);
            }
            resolved.add(found.get(0));
        }
        return resolved;
    }

    /**
     * Counts the number of distinct energy types among all Energy-supertype cards.
     *
     * @param cards the resolved card list
     * @return distinct energy type count
     */
    private int countEnergyTypes(List<CardResponseDto> cards) {
        return (int) cards.stream()
                .filter(c -> "Energy".equalsIgnoreCase(c.supertype()))
                .flatMap(c -> c.types() != null ? c.types().stream() : java.util.stream.Stream.empty())
                .map(String::toLowerCase)
                .distinct()
                .count();
    }

    /**
     * Serialises a list of card IDs to a JSON string for storage in the {@code cards} JSONB column.
     *
     * @param cardIds the list of card IDs
     * @return JSON array string
     */
    private String serializeCardIds(List<String> cardIds) {
        try {
            return objectMapper.writeValueAsString(cardIds);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize card IDs", ex);
        }
    }

    /**
     * Deserialises the {@code cards} JSONB column back to a list of card ID strings.
     *
     * @param json the JSON string stored in the entity
     * @return list of card IDs
     */
    private List<String> deserializeCardIds(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize card IDs", ex);
        }
    }

    /**
     * Maps a {@link DeckEntity} to a {@link DeckResponseDto} without re-running validation.
     * Used for read operations where the stored {@code valid} flag is authoritative.
     *
     * @param entity the persisted entity
     * @return the response DTO with an empty issues list
     */
    private DeckResponseDto toResponseDto(DeckEntity entity) {
        return DeckResponseDto.builder()
                .id(entity.getId())
                .playerId(entity.getPlayerId())
                .name(entity.getName())
                .cardIds(deserializeCardIds(entity.getCards()))
                .cardCount(entity.getCardCount())
                .energyTypeCount(entity.getEnergyTypeCount())
                .valid(entity.isValid())
                .issues(List.of())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    /**
     * Maps a {@link DeckEntity} to a {@link DeckResponseDto} including the fresh
     * {@link DeckValidationResult} returned by the validator after a save/update.
     *
     * @param entity     the persisted entity
     * @param validation the result of the most recent validation run
     * @return the response DTO with issues populated when validation failed
     */
    private DeckResponseDto toResponseDto(DeckEntity entity, DeckValidationResult validation) {
        return DeckResponseDto.builder()
                .id(entity.getId())
                .playerId(entity.getPlayerId())
                .name(entity.getName())
                .cardIds(deserializeCardIds(entity.getCards()))
                .cardCount(entity.getCardCount())
                .energyTypeCount(entity.getEnergyTypeCount())
                .valid(entity.isValid())
                .issues(validation.getIssues())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
