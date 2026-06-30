package ar.edu.utn.frc.tup.piii.cache;

import ar.edu.utn.frc.tup.piii.dtos.external.CardQuery;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.dtos.external.SetData;
import ar.edu.utn.frc.tup.piii.entities.CardCacheEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardCacheJpaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PokemonTCGClientTest {

    @Mock private PokemonTCGApiCaller caller;
    @Mock private CardCacheJpaRepository cacheRepository;

    private PokemonTCGClient client;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private PokemonTcgCardDto card;

    @BeforeEach
    void setUp() {
        client = new PokemonTCGClient(caller, cacheRepository, objectMapper);
        card = new PokemonTcgCardDto("xy1-1", "Pikachu", "Pokémon", null, "60",
                null, null, null, null, null, null, null, null, null);
    }

    // ─── getCardById ──────────────────────────────────────────────────────────

    @Test
    void getCardById_circuitClosed_success_returnsCard() {
        when(caller.fetchCardById("xy1-1")).thenReturn(card);
        Optional<PokemonTcgCardDto> result = client.getCardById("xy1-1");
        assertThat(result).contains(card);
    }

    @Test
    void getCardById_circuitClosed_success_nullResult_returnsEmpty() {
        when(caller.fetchCardById("xy1-1")).thenReturn(null);
        Optional<PokemonTcgCardDto> result = client.getCardById("xy1-1");
        assertThat(result).isEmpty();
    }

    @Test
    void getCardById_apiThrows_fallsBackToCache_hit() throws Exception {
        when(caller.fetchCardById("xy1-1")).thenThrow(new RuntimeException("timeout"));
        CardCacheEntity entity = new CardCacheEntity();
        entity.setCardId("xy1-1");
        entity.setCardData(objectMapper.writeValueAsString(card));
        when(cacheRepository.findById("xy1-1")).thenReturn(Optional.of(entity));

        Optional<PokemonTcgCardDto> result = client.getCardById("xy1-1");
        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo("xy1-1");
    }

    @Test
    void getCardById_apiThrows_fallsBackToCache_miss() {
        when(caller.fetchCardById("xy1-1")).thenThrow(new RuntimeException("timeout"));
        when(cacheRepository.findById("xy1-1")).thenReturn(Optional.empty());

        Optional<PokemonTcgCardDto> result = client.getCardById("xy1-1");
        assertThat(result).isEmpty();
    }

    // ─── searchCards ─────────────────────────────────────────────────────────

    @Test
    void searchCards_success_returnsResults() {
        CardQuery query = new CardQuery("Pikachu", null, null, null);
        when(caller.fetchCards(anyString())).thenReturn(List.of(card));
        assertThat(client.searchCards(query)).containsExactly(card);
    }

    @Test
    void searchCards_apiThrows_fallsBackToCache() throws Exception {
        CardQuery query = new CardQuery("Pikachu", null, null, null);
        when(caller.fetchCards(anyString())).thenThrow(new RuntimeException("err"));
        CardCacheEntity entity = new CardCacheEntity();
        entity.setCardId("xy1-1");
        entity.setCardData(objectMapper.writeValueAsString(card));
        when(cacheRepository.searchByName("Pikachu")).thenReturn(List.of(entity));

        assertThat(client.searchCards(query)).hasSize(1);
    }

    // ─── getCardsBySet ────────────────────────────────────────────────────────

    @Test
    void getCardsBySet_success_returnsResults() {
        when(caller.fetchCards("set.id:xy1")).thenReturn(List.of(card));
        assertThat(client.getCardsBySet("xy1")).containsExactly(card);
    }

    @Test
    void getCardsBySet_apiThrows_fallsBackToCache() throws Exception {
        when(caller.fetchCards("set.id:xy1")).thenThrow(new RuntimeException("err"));
        CardCacheEntity entity = new CardCacheEntity();
        entity.setCardId("xy1-1");
        entity.setCardData(objectMapper.writeValueAsString(card));
        when(cacheRepository.findBySetCode("xy1")).thenReturn(List.of(entity));

        assertThat(client.getCardsBySet("xy1")).hasSize(1);
    }

    // ─── getSetInfo ───────────────────────────────────────────────────────────

    @Test
    void getSetInfo_success_returnsSet() {
        SetData setData = new SetData("xy1", "XY Base", "XY", 100, 100, "2014-02-05");
        when(caller.fetchSetById("xy1")).thenReturn(setData);
        assertThat(client.getSetInfo("xy1")).contains(setData);
    }

    @Test
    void getSetInfo_apiReturnsNull_returnsEmpty() {
        when(caller.fetchSetById("xy1")).thenReturn(null);
        assertThat(client.getSetInfo("xy1")).isEmpty();
    }

    @Test
    void getSetInfo_apiThrows_returnsEmpty() {
        when(caller.fetchSetById("xy1")).thenThrow(new RuntimeException("err"));
        assertThat(client.getSetInfo("xy1")).isEmpty();
    }

    // ─── circuit breaker opens after threshold ────────────────────────────────

    @Test
    void circuitBreaker_opensAfter3Failures_fallsBackWithoutCalling() throws Exception {
        // trigger 3 failures to open circuit
        when(caller.fetchCardById(anyString())).thenThrow(new RuntimeException("fail"));
        when(cacheRepository.findById(anyString())).thenReturn(Optional.empty());

        client.getCardById("xy1-1");
        client.getCardById("xy1-1");
        client.getCardById("xy1-1");

        // circuit is now open; next call should not hit caller
        reset(caller);
        client.getCardById("xy1-1");
        verify(caller, never()).fetchCardById(anyString());
    }

    // ─── toQueryString branches ───────────────────────────────────────────────

    @Test
    void searchCards_allQueryFields_buildsFullQueryString() {
        CardQuery query = new CardQuery("Pikachu", "xy1", "Fire", "Rare");
        when(caller.fetchCards("name:Pikachu set.id:xy1 types:Fire rarity:Rare")).thenReturn(List.of());
        assertThat(client.searchCards(query)).isEmpty();
    }

    @Test
    void searchCards_noQueryFields_buildsEmptyQueryString() {
        CardQuery query = new CardQuery(null, null, null, null);
        when(caller.fetchCards("")).thenReturn(List.of());
        assertThat(client.searchCards(query)).isEmpty();
    }
}
