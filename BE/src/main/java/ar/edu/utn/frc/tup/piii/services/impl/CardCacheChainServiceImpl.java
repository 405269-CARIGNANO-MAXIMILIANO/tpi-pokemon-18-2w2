package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.cache.L1CardCache;
import ar.edu.utn.frc.tup.piii.cache.L2CardCache;
import ar.edu.utn.frc.tup.piii.cache.PokemonTCGClient;
import ar.edu.utn.frc.tup.piii.dtos.external.CardQuery;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.services.CardCacheChainService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Orchestrates the three-layer cache chain: L1 (Caffeine) → L2 (PostgreSQL) → L3 (API).
 * High-level callers should use this service instead of touching individual cache layers.
 */
@Slf4j
@Service
public class CardCacheChainServiceImpl implements CardCacheChainService {

    private final L1CardCache l1Cache;
    private final L2CardCache l2Cache;
    private final PokemonTCGClient pokemonClient;

    public CardCacheChainServiceImpl(L1CardCache l1Cache,
                                     L2CardCache l2Cache,
                                     PokemonTCGClient pokemonClient) {
        this.l1Cache = l1Cache;
        this.l2Cache = l2Cache;
        this.pokemonClient = pokemonClient;
    }

    // ── chain methods ─────────────────────────────────────────────────────────

    /**
     * Retrieves a card by ID traversing L1 → L2 → L3.
     * On L2 or L3 hits, the result is written back to the upstream layers.
     *
     * @param cardId Pokemon TCG API card identifier (e.g. "base1-4")
     * @return card data, or empty if not found in any layer
     */
    @Override
    public Optional<PokemonTcgCardDto> getCard(String cardId) {
        Optional<PokemonTcgCardDto> l1 = l1Cache.getIfPresent(cardId);
        if (l1.isPresent()) {
            log.debug("L1 hit card={}", cardId);
            return l1;
        }

        Optional<PokemonTcgCardDto> l2 = l2Cache.getFromDB(cardId);
        if (l2.isPresent()) {
            log.debug("L2 hit card={} — warming L1", cardId);
            l1Cache.put(cardId, l2.get());
            return l2;
        }

        log.debug("Full miss — fetching from API card={}", cardId);
        Optional<PokemonTcgCardDto> l3 = fetchFromAPI(cardId);
        l3.ifPresent(dto -> {
            l2Cache.putToDB(cardId, dto, null);
            l1Cache.put(cardId, dto);
        });
        return l3;
    }

    /**
     * Searches cards by query criteria, checking L2 before hitting the API.
     *
     * @param query search criteria (name, setCode, type, rarity)
     * @return list of matching cards
     */
    @Override
    public List<PokemonTcgCardDto> searchCards(CardQuery query) {
        List<PokemonTcgCardDto> l2 = l2Cache.searchByName(query.name());
        if (!l2.isEmpty()) {
            return l2;
        }
        return searchInAPI(query);
    }

    /**
     * Returns all cards belonging to a set, checking L2 before hitting the API.
     * On API hit, results are written back to L2.
     *
     * @param setCode set identifier (e.g. "base1")
     * @return list of cards in the set
     */
    @Override
    public List<PokemonTcgCardDto> getCardsBySet(String setCode) {
        List<PokemonTcgCardDto> l2 = l2Cache.findBySetCode(setCode);
        if (!l2.isEmpty()) {
            return l2;
        }
        List<PokemonTcgCardDto> apiResult = pokemonClient.getCardsBySet(setCode);
        apiResult.forEach(dto -> l2Cache.putToDB(dto.id(), dto, null));
        return apiResult;
    }

    // ── L3 methods ────────────────────────────────────────────────────────────

    /**
     * Fetches a single card directly from the external API (L3).
     * The circuit breaker in {@link PokemonTCGClient} protects this call.
     *
     * @param cardId Pokemon TCG API card identifier
     * @return card data, or empty if the API returned nothing or the circuit is open
     */
    @Override
    public Optional<PokemonTcgCardDto> fetchFromAPI(String cardId) {
        return pokemonClient.getCardById(cardId);
    }

    /**
     * Searches cards directly in the external API (L3).
     *
     * @param query search criteria
     * @return list of matching cards from the API
     */
    @Override
    public List<PokemonTcgCardDto> searchInAPI(CardQuery query) {
        return pokemonClient.searchCards(query);
    }

    /**
     * Fetches multiple cards from the external API in parallel (L3).
     * Cards not found or failing are omitted from the result.
     *
     * @param cardIds list of Pokemon TCG API card identifiers
     * @return map of card ID to card data for cards that were found
     */
    @Override
    public Map<String, PokemonTcgCardDto> bulkFetchAPI(List<String> cardIds) {
        List<CompletableFuture<Map.Entry<String, Optional<PokemonTcgCardDto>>>> futures =
                cardIds.stream()
                        .map(id -> CompletableFuture.supplyAsync(
                                () -> Map.entry(id, fetchFromAPI(id))
                        ))
                        .toList();

        return futures.stream()
                .map(CompletableFuture::join)
                .filter(e -> e.getValue().isPresent())
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().get()));
    }
}
