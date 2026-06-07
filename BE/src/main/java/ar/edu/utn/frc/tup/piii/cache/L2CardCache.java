package ar.edu.utn.frc.tup.piii.cache;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.entities.CardCacheEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardCacheJpaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
public class L2CardCache {

    private final CardCacheJpaRepository repository;
    private final ObjectMapper objectMapper;
    private final long ttlHours;

    public L2CardCache(CardCacheJpaRepository repository,
                       ObjectMapper objectMapper,
                       @Value("${pokemontcg.cache.l2.ttl-hours:24}") long ttlHours) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.ttlHours = ttlHours;
    }

    /**
     * Searches cached cards by name fragment, excluding expired entries.
     *
     * @param name name fragment to search; null returns all non-expired entries
     * @return list of matching, non-expired cards
     */
    @Transactional(readOnly = true)
    public List<PokemonTcgCardDto> searchByName(String name) {
        LocalDateTime now = LocalDateTime.now();
        return repository.searchByName(name).stream()
                .filter(e -> e.getExpiresAt().isAfter(now))
                .map(this::deserialize)
                .toList();
    }

    /**
     * Returns cached cards belonging to a set, excluding expired entries.
     *
     * @param setCode set identifier (e.g. "base1")
     * @return list of non-expired cards for that set
     */
    @Transactional(readOnly = true)
    public List<PokemonTcgCardDto> findBySetCode(String setCode) {
        LocalDateTime now = LocalDateTime.now();
        return repository.findBySetCode(setCode).stream()
                .filter(e -> e.getExpiresAt().isAfter(now))
                .map(this::deserialize)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<PokemonTcgCardDto> getFromDB(String cardId) {
        return repository.findById(cardId)
                .filter(e -> e.getExpiresAt().isAfter(LocalDateTime.now()))
                .map(this::deserialize);
    }

    @Transactional
    public void putToDB(String cardId, PokemonTcgCardDto data, String etag) {
        CardCacheEntity entity = repository.findById(cardId).orElseGet(() -> {
            CardCacheEntity e = new CardCacheEntity();
            e.setCardId(cardId);
            return e;
        });
        try {
            entity.setCardData(objectMapper.writeValueAsString(data));
            entity.setEtag(etag);
            entity.setCachedAt(LocalDateTime.now());
            entity.setExpiresAt(LocalDateTime.now().plusHours(ttlHours));
            repository.save(entity);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize card id=" + cardId, ex);
        }
    }

    @Transactional
    public int invalidateByETag(String etag) {
        int count = repository.deleteByEtag(etag);
        log.info("L2 invalidated {} entries with etag={}", count, etag);
        return count;
    }

    /**
     * Extends expires_at for all currently expired entries by the configured TTL.
     * Does not re-fetch data from the API.
     */
    @Transactional
    public int refreshExpired() {
        LocalDateTime newExpiry = LocalDateTime.now().plusHours(ttlHours);
        int count = repository.updateExpiredEntries(newExpiry);
        log.info("L2 refreshed {} expired entries — new expiry={}", count, newExpiry);
        return count;
    }

    @Transactional
    public int cleanupExpired() {
        int count = repository.deleteExpired();
        log.info("L2 cleaned up {} expired entries", count);
        return count;
    }

    private PokemonTcgCardDto deserialize(CardCacheEntity entity) {
        try {
            return objectMapper.readValue(entity.getCardData(), PokemonTcgCardDto.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize card id=" + entity.getCardId(), ex);
        }
    }
}
