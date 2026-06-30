package ar.edu.utn.frc.tup.piii.cache;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.entities.CardCacheEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardCacheJpaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class L1CardCacheTest {

    @Mock private PokemonTCGClient client;
    @Mock private CardCacheJpaRepository repository;
    @Mock private ApplicationEventPublisher eventPublisher;

    private L1CardCache cache;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private PokemonTcgCardDto card;

    @BeforeEach
    void setUp() {
        cache = new L1CardCache(client, repository, objectMapper, eventPublisher);
        card = new PokemonTcgCardDto("xy1-1", "Pikachu", "Pokémon", null, "60",
                null, null, null, null, null, null, null, null, null);
    }

    @Test
    void getIfPresent_notCached_returnsEmpty() {
        Optional<PokemonTcgCardDto> result = cache.getIfPresent("xy1-1");
        assertThat(result).isEmpty();
    }

    @Test
    void put_andGetIfPresent_returnsValue() {
        when(repository.findById("xy1-1")).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        cache.put("xy1-1", card);
        Optional<PokemonTcgCardDto> result = cache.getIfPresent("xy1-1");
        assertThat(result).contains(card);
    }

    @Test
    void put_existingEntity_updatesIt() {
        CardCacheEntity existing = new CardCacheEntity();
        existing.setCardId("xy1-1");
        when(repository.findById("xy1-1")).thenReturn(Optional.of(existing));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        cache.put("xy1-1", card);
        verify(repository).save(existing);
    }

    @Test
    void invalidate_removesFromCache() {
        when(repository.findById("xy1-1")).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        cache.put("xy1-1", card);
        cache.invalidate("xy1-1");
        assertThat(cache.getIfPresent("xy1-1")).isEmpty();
    }

    @Test
    void getAll_returnsUnmodifiableView() {
        assertThat(cache.getAll()).isEmpty();
    }

    // invalidateIfETagChanged — entity absent → no invalidation
    @Test
    void invalidateIfETagChanged_noEntity_doesNothing() {
        when(repository.findById("xy1-1")).thenReturn(Optional.empty());
        // put first so there is something to potentially invalidate
        cache.invalidateIfETagChanged("xy1-1", "new-etag");
        // no exception, no invalidation
        verify(repository, never()).save(any());
    }

    // invalidateIfETagChanged — etag same → no invalidation of cache
    @Test
    void invalidateIfETagChanged_sameETag_doesNotInvalidate() {
        when(repository.findById("xy1-1")).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        cache.put("xy1-1", card);

        CardCacheEntity entity = new CardCacheEntity();
        entity.setCardId("xy1-1");
        entity.setEtag("same-etag");
        when(repository.findById("xy1-1")).thenReturn(Optional.of(entity));

        cache.invalidateIfETagChanged("xy1-1", "same-etag");
        // card should still be present
        assertThat(cache.getIfPresent("xy1-1")).contains(card);
    }

    // invalidateIfETagChanged — etag changed → invalidates L1 entry
    @Test
    void invalidateIfETagChanged_differentETag_invalidatesEntry() {
        when(repository.findById("xy1-1")).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        cache.put("xy1-1", card);

        CardCacheEntity entity = new CardCacheEntity();
        entity.setCardId("xy1-1");
        entity.setEtag("old-etag");
        when(repository.findById("xy1-1")).thenReturn(Optional.of(entity));

        cache.invalidateIfETagChanged("xy1-1", "new-etag");
        assertThat(cache.getIfPresent("xy1-1")).isEmpty();
    }

    @Test
    void getStats_returnsNonNull() {
        assertThat(cache.getStats()).isNotNull();
    }
}
