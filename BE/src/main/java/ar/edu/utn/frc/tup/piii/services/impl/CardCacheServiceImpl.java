package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgApiResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.entities.CardCacheEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardCacheJpaRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service responsible for populating and querying the local cards cache.
 *
 * <p>On application startup, fetches the XY1 (XY Base Set) card list from the
 * Pokemon TCG API and stores it as JSONB in {@code cards_cache}. Subsequent
 * starts are idempotent: the import is skipped when the table already holds
 * at least 146 cards.
 */
@Slf4j
@Service
public class CardCacheServiceImpl implements CardCacheService {

    private static final int MINIMUM_CACHED_CARDS = 146;
    private static final String CARDS_QUERY_URL = "/cards?q=set.id:xy1&pageSize=250";

    private final CardCacheJpaRepository repository;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    @Autowired
    public CardCacheServiceImpl(CardCacheJpaRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder()
                .baseUrl("https://api.pokemontcg.io/v2")
                .build();
    }

    CardCacheServiceImpl(CardCacheJpaRepository repository, ObjectMapper objectMapper, RestClient restClient) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.restClient = restClient;
    }

    /**
     * Imports XY1 cards from the Pokemon TCG API on first startup.
     *
     * <p>If the cache already contains at least {@value #MINIMUM_CACHED_CARDS}
     * rows the method returns immediately without touching the API.
     * All cards are persisted in a single {@code saveAll()} call for
     * optimal batch-insert performance.
     */
    @Override
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void loadCardsOnStartup() {
        if (repository.count() >= MINIMUM_CACHED_CARDS) {
            log.info("Cards cache already populated ({} cards) — skipping import.", repository.count());
            return;
        }

        log.info("Cards cache is empty or incomplete — fetching from Pokemon TCG API…");

        try {
            var response = restClient.get()
                    .uri(CARDS_QUERY_URL)
                    .retrieve()
                    .body(PokemonTcgApiResponseDto.class);

            if (response == null || response.data() == null || response.data().isEmpty()) {
                log.warn("Pokemon TCG API returned an empty response — cache will not be populated.");
                return;
            }

            var entities = response.data().stream()
                    .map(this::toEntity)
                    .toList();

            repository.saveAll(entities);
            log.info("Cards cache populated with {} cards.", entities.size());

        } catch (Exception ex) {
            log.error("Failed to fetch cards from Pokemon TCG API — application will start without card cache: {}",
                    ex.getMessage(), ex);
        }
    }

    /**
     * Searches cached cards by name fragment.
     *
     * @param name optional name filter; {@code null} returns all cached cards
     * @return list of matching cards mapped to the public response DTO
     */
    @Override
    @Transactional(readOnly = true)
    public List<CardResponseDto> searchCards(String name) {
        return repository.searchByName(name).stream()
                .map(this::toResponseDto)
                .toList();
    }

    // --- private helpers ---

    private CardCacheEntity toEntity(PokemonTcgCardDto card) {
        try {
            var entity = new CardCacheEntity();
            entity.setCardId(card.id());
            entity.setCardData(objectMapper.writeValueAsString(card));
            entity.setCachedAt(LocalDateTime.now());
            entity.setExpiresAt(LocalDateTime.now().plusHours(24));
            return entity;
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize card with id=" + card.id(), ex);
        }
    }

    private CardResponseDto toResponseDto(CardCacheEntity entity) {
        try {
            var card = objectMapper.readValue(entity.getCardData(), PokemonTcgCardDto.class);
            return new CardResponseDto(
                    card.id(),
                    card.name(),
                    card.supertype(),
                    card.subtypes(),
                    card.hp(),
                    card.types(),
                    card.evolvesFrom(),
                    card.attacks(),
                    card.abilities(),
                    card.weaknesses(),
                    card.resistances(),
                    card.retreatCost(),
                    card.rarity(),
                    card.images()
            );
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize cached card with id=" + entity.getCardId(), ex);
        }
    }
}
