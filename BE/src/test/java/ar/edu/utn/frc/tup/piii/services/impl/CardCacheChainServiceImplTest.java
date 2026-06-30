package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.cache.L1CardCache;
import ar.edu.utn.frc.tup.piii.cache.L2CardCache;
import ar.edu.utn.frc.tup.piii.cache.PokemonTCGClient;
import ar.edu.utn.frc.tup.piii.dtos.external.CardQuery;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardCacheChainServiceImplTest {

    @Mock private L1CardCache l1Cache;
    @Mock private L2CardCache l2Cache;
    @Mock private PokemonTCGClient pokemonClient;

    private CardCacheChainServiceImpl service;

    private PokemonTcgCardDto card;

    @BeforeEach
    void setUp() {
        service = new CardCacheChainServiceImpl(l1Cache, l2Cache, pokemonClient);
        card = new PokemonTcgCardDto("xy1-1", "Pikachu", "Pokémon", null, "60",
                null, null, null, null, null, null, null, null, null);
    }

    // getCard — L1 hit
    @Test
    void getCard_l1Hit_returnsFromL1() {
        when(l1Cache.getIfPresent("xy1-1")).thenReturn(Optional.of(card));
        Optional<PokemonTcgCardDto> result = service.getCard("xy1-1");
        assertThat(result).contains(card);
        verifyNoInteractions(l2Cache, pokemonClient);
    }

    // getCard — L1 miss, L2 hit
    @Test
    void getCard_l2Hit_putsInL1AndReturns() {
        when(l1Cache.getIfPresent("xy1-1")).thenReturn(Optional.empty());
        when(l2Cache.getFromDB("xy1-1")).thenReturn(Optional.of(card));
        Optional<PokemonTcgCardDto> result = service.getCard("xy1-1");
        assertThat(result).contains(card);
        verify(l1Cache).put("xy1-1", card);
        verifyNoInteractions(pokemonClient);
    }

    // getCard — L1 miss, L2 miss, API hit
    @Test
    void getCard_apiHit_putsInBothCaches() {
        when(l1Cache.getIfPresent("xy1-1")).thenReturn(Optional.empty());
        when(l2Cache.getFromDB("xy1-1")).thenReturn(Optional.empty());
        when(pokemonClient.getCardById("xy1-1")).thenReturn(Optional.of(card));
        Optional<PokemonTcgCardDto> result = service.getCard("xy1-1");
        assertThat(result).contains(card);
        verify(l2Cache).putToDB("xy1-1", card, null);
        verify(l1Cache).put("xy1-1", card);
    }

    // getCard — full miss
    @Test
    void getCard_fullMiss_returnsEmpty() {
        when(l1Cache.getIfPresent("xy1-1")).thenReturn(Optional.empty());
        when(l2Cache.getFromDB("xy1-1")).thenReturn(Optional.empty());
        when(pokemonClient.getCardById("xy1-1")).thenReturn(Optional.empty());
        Optional<PokemonTcgCardDto> result = service.getCard("xy1-1");
        assertThat(result).isEmpty();
        verify(l2Cache, never()).putToDB(any(), any(), any());
        verify(l1Cache, never()).put(any(), any());
    }

    // searchCards — L2 hit
    @Test
    void searchCards_l2Hit_returnsFromL2() {
        CardQuery query = new CardQuery("Pikachu", null, null, null);
        when(l2Cache.searchByName("Pikachu")).thenReturn(List.of(card));
        List<PokemonTcgCardDto> result = service.searchCards(query);
        assertThat(result).containsExactly(card);
        verifyNoInteractions(pokemonClient);
    }

    // searchCards — L2 miss, falls through to API
    @Test
    void searchCards_l2Miss_callsAPI() {
        CardQuery query = new CardQuery("Pikachu", null, null, null);
        when(l2Cache.searchByName("Pikachu")).thenReturn(List.of());
        when(pokemonClient.searchCards(query)).thenReturn(List.of(card));
        List<PokemonTcgCardDto> result = service.searchCards(query);
        assertThat(result).containsExactly(card);
    }

    // getCardsBySet — L2 hit
    @Test
    void getCardsBySet_l2Hit_returnsFromL2() {
        when(l2Cache.findBySetCode("xy1")).thenReturn(List.of(card));
        List<PokemonTcgCardDto> result = service.getCardsBySet("xy1");
        assertThat(result).containsExactly(card);
        verifyNoInteractions(pokemonClient);
    }

    // getCardsBySet — L2 miss, calls API and stores in L2
    @Test
    void getCardsBySet_l2Miss_callsAPIAndStores() {
        when(l2Cache.findBySetCode("xy1")).thenReturn(List.of());
        when(pokemonClient.getCardsBySet("xy1")).thenReturn(List.of(card));
        List<PokemonTcgCardDto> result = service.getCardsBySet("xy1");
        assertThat(result).containsExactly(card);
        verify(l2Cache).putToDB("xy1-1", card, null);
    }

    // bulkFetchAPI — filters missing cards
    @Test
    void bulkFetchAPI_mixedResults_returnsOnlyPresent() {
        when(l1Cache.getIfPresent("xy1-1")).thenReturn(Optional.of(card));
        when(l1Cache.getIfPresent("missing")).thenReturn(Optional.empty());
        when(l2Cache.getFromDB("missing")).thenReturn(Optional.empty());
        when(pokemonClient.getCardById("missing")).thenReturn(Optional.empty());

        Map<String, PokemonTcgCardDto> result = service.bulkFetchAPI(List.of("xy1-1", "missing"));
        assertThat(result).containsOnlyKeys("xy1-1");
    }
}
