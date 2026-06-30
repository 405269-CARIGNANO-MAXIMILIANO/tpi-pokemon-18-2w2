package ar.edu.utn.frc.tup.piii.cache;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.entities.CardCacheEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardCacheJpaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class L2CardCacheTest {

    @Mock
    private CardCacheJpaRepository repository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private L2CardCache cache;

    private PokemonTcgCardDto card;
    private CardCacheEntity freshEntity;

    @BeforeEach
    void setUp() throws Exception {
        cache = new L2CardCache(repository, objectMapper, 24L);
        card = new PokemonTcgCardDto("xy1-1", "Pikachu", "Pokémon", null, "60",
                null, null, null, null, null, null, null, null, null);

        freshEntity = new CardCacheEntity();
        freshEntity.setCardId("xy1-1");
        freshEntity.setCardData(objectMapper.writeValueAsString(card));
        freshEntity.setEtag("etag-1");
        freshEntity.setCachedAt(LocalDateTime.now());
        freshEntity.setExpiresAt(LocalDateTime.now().plusHours(24));
    }

    // ── getFromDB ──────────────────────────────────────────────────────────────

    @Test
    void getFromDB_hit_notExpired_returnsCard() {
        when(repository.findById("xy1-1")).thenReturn(Optional.of(freshEntity));
        Optional<PokemonTcgCardDto> result = cache.getFromDB("xy1-1");
        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo("xy1-1");
    }

    @Test
    void getFromDB_hit_expired_returnsEmpty() {
        freshEntity.setExpiresAt(LocalDateTime.now().minusHours(1));
        when(repository.findById("xy1-1")).thenReturn(Optional.of(freshEntity));
        Optional<PokemonTcgCardDto> result = cache.getFromDB("xy1-1");
        assertThat(result).isEmpty();
    }

    @Test
    void getFromDB_miss_returnsEmpty() {
        when(repository.findById("xy1-1")).thenReturn(Optional.empty());
        Optional<PokemonTcgCardDto> result = cache.getFromDB("xy1-1");
        assertThat(result).isEmpty();
    }

    // ── putToDB ────────────────────────────────────────────────────────────────

    @Test
    void putToDB_newEntity_savesCorrectly() {
        when(repository.findById("xy1-1")).thenReturn(Optional.empty());
        cache.putToDB("xy1-1", card, "etag-1");
        verify(repository).save(any(CardCacheEntity.class));
    }

    @Test
    void putToDB_existingEntity_updatesCorrectly() {
        when(repository.findById("xy1-1")).thenReturn(Optional.of(freshEntity));
        cache.putToDB("xy1-1", card, "etag-2");
        ArgumentCaptor<CardCacheEntity> captor = ArgumentCaptor.forClass(CardCacheEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getEtag()).isEqualTo("etag-2");
    }

    @Test
    void putToDB_serializationFails_throwsIllegalState() {
        ObjectMapper brokenMapper = mock(ObjectMapper.class);
        L2CardCache brokenCache = new L2CardCache(repository, brokenMapper, 24L);
        when(repository.findById(anyString())).thenReturn(Optional.empty());
        try {
            when(brokenMapper.writeValueAsString(any())).thenThrow(new com.fasterxml.jackson.core.JsonProcessingException("fail") {});
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            // won't throw here
        }
        assertThatThrownBy(() -> brokenCache.putToDB("xy1-1", card, "etag"))
                .isInstanceOf(IllegalStateException.class);
    }

    // ── searchByName ───────────────────────────────────────────────────────────

    @Test
    void searchByName_withFreshEntries_returnsCards() {
        when(repository.searchByName("Pikachu")).thenReturn(List.of(freshEntity));
        List<PokemonTcgCardDto> result = cache.searchByName("Pikachu");
        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Pikachu");
    }

    @Test
    void searchByName_withExpiredEntries_returnsEmpty() {
        freshEntity.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(repository.searchByName("Pikachu")).thenReturn(List.of(freshEntity));
        List<PokemonTcgCardDto> result = cache.searchByName("Pikachu");
        assertThat(result).isEmpty();
    }

    @Test
    void searchByName_noEntries_returnsEmpty() {
        when(repository.searchByName(any())).thenReturn(List.of());
        assertThat(cache.searchByName("Unknown")).isEmpty();
    }

    // ── findBySetCode ──────────────────────────────────────────────────────────

    @Test
    void findBySetCode_withFreshEntries_returnsCards() {
        when(repository.findBySetCode("xy1")).thenReturn(List.of(freshEntity));
        List<PokemonTcgCardDto> result = cache.findBySetCode("xy1");
        assertThat(result).hasSize(1);
    }

    @Test
    void findBySetCode_withExpiredEntries_returnsEmpty() {
        freshEntity.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(repository.findBySetCode("xy1")).thenReturn(List.of(freshEntity));
        assertThat(cache.findBySetCode("xy1")).isEmpty();
    }

    @Test
    void findBySetCode_noEntries_returnsEmpty() {
        when(repository.findBySetCode(anyString())).thenReturn(List.of());
        assertThat(cache.findBySetCode("bad-set")).isEmpty();
    }

    // ── invalidateByETag ───────────────────────────────────────────────────────

    @Test
    void invalidateByETag_deletesAndReturnsCount() {
        when(repository.deleteByEtag("etag-1")).thenReturn(3);
        int result = cache.invalidateByETag("etag-1");
        assertThat(result).isEqualTo(3);
    }

    @Test
    void invalidateByETag_nothingDeleted_returnsZero() {
        when(repository.deleteByEtag("nonexistent")).thenReturn(0);
        assertThat(cache.invalidateByETag("nonexistent")).isEqualTo(0);
    }

    // ── refreshExpired ─────────────────────────────────────────────────────────

    @Test
    void refreshExpired_returnsUpdatedCount() {
        when(repository.updateExpiredEntries(any(LocalDateTime.class))).thenReturn(5);
        int result = cache.refreshExpired();
        assertThat(result).isEqualTo(5);
    }

    // ── cleanupExpired ─────────────────────────────────────────────────────────

    @Test
    void cleanupExpired_returnsDeletedCount() {
        when(repository.deleteExpired()).thenReturn(2);
        int result = cache.cleanupExpired();
        assertThat(result).isEqualTo(2);
    }

    // ── deserialize error branch ───────────────────────────────────────────────

    @Test
    void getFromDB_corruptJson_throwsIllegalState() {
        CardCacheEntity corruptEntity = new CardCacheEntity();
        corruptEntity.setCardId("bad-1");
        corruptEntity.setCardData("not-json");
        corruptEntity.setExpiresAt(LocalDateTime.now().plusHours(1));
        when(repository.findById("bad-1")).thenReturn(Optional.of(corruptEntity));
        assertThatThrownBy(() -> cache.getFromDB("bad-1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("bad-1");
    }
}
