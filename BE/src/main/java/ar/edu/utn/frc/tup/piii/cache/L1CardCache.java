package ar.edu.utn.frc.tup.piii.cache;

import ar.edu.utn.frc.tup.piii.cache.events.CacheHitEvent;
import ar.edu.utn.frc.tup.piii.cache.events.CacheMissEvent;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.entities.CardCacheEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardCacheJpaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jmx.export.annotation.ManagedOperation;
import org.springframework.jmx.export.annotation.ManagedResource;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@ManagedResource(
        objectName = "ar.edu.utn.frc.tup.piii:type=L1CardCache",
        description = "L1 in-memory Caffeine card cache"
)
public class L1CardCache {

    private static final long MAX_WEIGHT_BYTES = 50L * 1024 * 1024;
    private static final int TTL_MINUTES = 10;
    private static final int REFRESH_MINUTES = 8;

    private final AsyncLoadingCache<String, PokemonTcgCardDto> cache;
    private final CardCacheJpaRepository repository;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    public L1CardCache(PokemonTCGClient client,
                       CardCacheJpaRepository repository,
                       ObjectMapper objectMapper,
                       ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;

        this.cache = Caffeine.newBuilder()
                .maximumWeight(MAX_WEIGHT_BYTES)
                .weigher((String key, PokemonTcgCardDto value) -> weigh(value))
                .expireAfterAccess(TTL_MINUTES, TimeUnit.MINUTES)
                .refreshAfterWrite(REFRESH_MINUTES, TimeUnit.MINUTES)
                .recordStats()
                .buildAsync((key, executor) ->
                        CompletableFuture.supplyAsync(
                                () -> client.getCardById(key).orElse(null),
                                executor
                        )
                );
    }

    /**
     * Returns the cached value without triggering a load if absent.
     * Use this when you want to check L1 before falling through to L2/L3.
     *
     * @param key card ID
     * @return cached value, or empty if not present in L1
     */
    public Optional<PokemonTcgCardDto> getIfPresent(String key) {
        return Optional.ofNullable(cache.synchronous().getIfPresent(key));
    }

    public Optional<PokemonTcgCardDto> get(String key) {
        boolean hit = cache.synchronous().getIfPresent(key) != null;
        try {
            PokemonTcgCardDto value = cache.get(key).join();
            publishEvent(key, hit);
            return Optional.ofNullable(value);
        } catch (CompletionException ex) {
            log.error("Async cache load failed for key={}: {}", key, ex.getMessage());
            publishEvent(key, false);
            return Optional.empty();
        }
    }

    public void put(String key, PokemonTcgCardDto data) {
        cache.synchronous().put(key, data);
        writeThrough(key, data);
    }

    public void invalidate(String key) {
        cache.synchronous().invalidate(key);
    }

    public Map<String, PokemonTcgCardDto> getAll() {
        return Collections.unmodifiableMap(cache.synchronous().asMap());
    }

    @ManagedOperation(description = "Returns Caffeine cache statistics")
    public CacheStats getStats() {
        return cache.synchronous().stats();
    }

    /**
     * Invalidates the L1 entry if the stored ETag differs from the provided one.
     * Called when the API returns a new ETag for a card.
     */
    public void invalidateIfETagChanged(String cardId, String newETag) {
        repository.findById(cardId).ifPresent(entity -> {
            if (!newETag.equals(entity.getEtag())) {
                cache.synchronous().invalidate(cardId);
                log.info("L1 invalidated card={} — ETag changed", cardId);
            }
        });
    }

    // ── private ───────────────────────────────────────────────────────────────

    private int weigh(PokemonTcgCardDto value) {
        try {
            return objectMapper.writeValueAsBytes(value).length;
        } catch (JsonProcessingException ex) {
            return 4096;
        }
    }

    private void writeThrough(String key, PokemonTcgCardDto data) {
        try {
            CardCacheEntity entity = repository.findById(key).orElseGet(() -> {
                CardCacheEntity e = new CardCacheEntity();
                e.setCardId(key);
                return e;
            });
            entity.setCardData(objectMapper.writeValueAsString(data));
            entity.setCachedAt(LocalDateTime.now());
            repository.save(entity);
        } catch (JsonProcessingException ex) {
            log.error("Write-through to L2 failed for card={}: {}", key, ex.getMessage());
        }
    }

    private void publishEvent(String key, boolean hit) {
        if (hit) {
            eventPublisher.publishEvent(new CacheHitEvent(this, key));
        } else {
            eventPublisher.publishEvent(new CacheMissEvent(this, key));
        }
    }
}
