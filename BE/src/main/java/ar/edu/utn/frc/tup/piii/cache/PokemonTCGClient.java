package ar.edu.utn.frc.tup.piii.cache;

import ar.edu.utn.frc.tup.piii.dtos.external.CardQuery;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.dtos.external.SetData;
import ar.edu.utn.frc.tup.piii.repositories.CardCacheJpaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Component
public class PokemonTCGClient {

    private static final int FAILURE_THRESHOLD = 3;
    private static final Duration CIRCUIT_OPEN_DURATION = Duration.ofSeconds(30);

    private final PokemonTCGApiCaller caller;
    private final CardCacheJpaRepository cacheRepository;
    private final ObjectMapper objectMapper;

    private final AtomicInteger failureCount = new AtomicInteger(0);
    private final AtomicReference<Instant> lastFailureTime = new AtomicReference<>(Instant.MIN);

    public PokemonTCGClient(PokemonTCGApiCaller caller,
                            CardCacheJpaRepository cacheRepository,
                            ObjectMapper objectMapper) {
        this.caller = caller;
        this.cacheRepository = cacheRepository;
        this.objectMapper = objectMapper;
    }

    public Optional<PokemonTcgCardDto> getCardById(String cardId) {
        if (isCircuitOpen()) {
            log.warn("Circuit open — returning cached card for id={}", cardId);
            return cachedCardById(cardId);
        }
        try {
            var result = caller.fetchCardById(cardId);
            resetCircuit();
            return Optional.ofNullable(result);
        } catch (Exception ex) {
            recordFailure(ex);
            return cachedCardById(cardId);
        }
    }

    public List<PokemonTcgCardDto> searchCards(CardQuery query) {
        if (isCircuitOpen()) {
            log.warn("Circuit open — returning cached cards for query={}", query);
            return cachedCardsByQuery(query);
        }
        try {
            var result = caller.fetchCards(toQueryString(query));
            resetCircuit();
            return result;
        } catch (Exception ex) {
            recordFailure(ex);
            return cachedCardsByQuery(query);
        }
    }

    public List<PokemonTcgCardDto> getCardsBySet(String setCode) {
        if (isCircuitOpen()) {
            log.warn("Circuit open — returning cached cards for set={}", setCode);
            return cachedCardsBySet(setCode);
        }
        try {
            var result = caller.fetchCards("set.id:" + setCode);
            resetCircuit();
            return result;
        } catch (Exception ex) {
            recordFailure(ex);
            return cachedCardsBySet(setCode);
        }
    }

    public Optional<SetData> getSetInfo(String setCode) {
        if (isCircuitOpen()) {
            log.warn("Circuit open — no cached set info available for set={}", setCode);
            return Optional.empty();
        }
        try {
            var result = caller.fetchSetById(setCode);
            resetCircuit();
            return Optional.ofNullable(result);
        } catch (Exception ex) {
            recordFailure(ex);
            return Optional.empty();
        }
    }

    // ── circuit breaker ───────────────────────────────────────────────────────

    private boolean isCircuitOpen() {
        if (failureCount.get() < FAILURE_THRESHOLD) return false;
        return Duration.between(lastFailureTime.get(), Instant.now()).compareTo(CIRCUIT_OPEN_DURATION) < 0;
    }

    private void recordFailure(Exception ex) {
        log.error("Pokemon TCG API call failed: {}", ex.getMessage());
        failureCount.incrementAndGet();
        lastFailureTime.set(Instant.now());
    }

    private void resetCircuit() {
        failureCount.set(0);
        lastFailureTime.set(Instant.MIN);
    }

    // ── cache fallbacks ───────────────────────────────────────────────────────

    private Optional<PokemonTcgCardDto> cachedCardById(String cardId) {
        return cacheRepository.findById(cardId).map(this::deserialize);
    }

    private List<PokemonTcgCardDto> cachedCardsByQuery(CardQuery query) {
        return cacheRepository.searchByName(query.name()).stream()
                .map(this::deserialize)
                .toList();
    }

    private List<PokemonTcgCardDto> cachedCardsBySet(String setCode) {
        return cacheRepository.findBySetCode(setCode).stream()
                .map(this::deserialize)
                .toList();
    }

    private PokemonTcgCardDto deserialize(ar.edu.utn.frc.tup.piii.entities.CardCacheEntity entity) {
        try {
            return objectMapper.readValue(entity.getCardData(), PokemonTcgCardDto.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize cached card id=" + entity.getCardId(), ex);
        }
    }

    // ── query builder ─────────────────────────────────────────────────────────

    private String toQueryString(CardQuery query) {
        StringBuilder sb = new StringBuilder();
        if (query.name() != null)    sb.append("name:").append(query.name()).append(" ");
        if (query.setCode() != null) sb.append("set.id:").append(query.setCode()).append(" ");
        if (query.type() != null)    sb.append("types:").append(query.type()).append(" ");
        if (query.rarity() != null)  sb.append("rarity:").append(query.rarity());
        return sb.toString().trim();
    }
}
