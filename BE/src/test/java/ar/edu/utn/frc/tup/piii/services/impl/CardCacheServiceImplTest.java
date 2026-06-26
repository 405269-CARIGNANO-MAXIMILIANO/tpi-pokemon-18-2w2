package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgApiResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.entities.CardCacheEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardCacheJpaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardCacheServiceImplTest {

    @Mock
    private CardCacheJpaRepository repository;

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestHeadersUriSpec<?> requestHeadersUriSpec;

    @Mock
    private RestClient.RequestHeadersSpec<?> requestHeadersSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private CardCacheServiceImpl service;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        service = new CardCacheServiceImpl(repository, objectMapper, restClient);
    }

    private void stubRestClientChain() {
        doReturn(requestHeadersUriSpec).when(restClient).get();
        doReturn(requestHeadersSpec).when(requestHeadersUriSpec).uri(anyString());
        doReturn(responseSpec).when(requestHeadersSpec).retrieve();
    }

    // --- loadCardsOnStartup ---

    @Test
    void loadCardsOnStartup_skipsWhenAlreadyCached() {
        when(repository.count()).thenReturn(200L);

        service.loadCardsOnStartup();

        verify(restClient, never()).get();
        verify(repository, never()).saveAll(any());
    }

    @Test
    void loadCardsOnStartup_skipsWhenCacheHasExactly146Cards() {
        when(repository.count()).thenReturn(146L);

        service.loadCardsOnStartup();

        verify(restClient, never()).get();
        verify(repository, never()).saveAll(any());
    }

    @Test
    void loadCardsOnStartup_importsWhenEmpty() {
        when(repository.count()).thenReturn(0L);

        var cards = buildCardList(146);
        var apiResponse = new PokemonTcgApiResponseDto(cards, 146, 1, 250);

        stubRestClientChain();
        doReturn(apiResponse).when(responseSpec).body(PokemonTcgApiResponseDto.class);

        service.loadCardsOnStartup();

        @SuppressWarnings("rawtypes")
        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(146);
    }

    @Test
    void loadCardsOnStartup_doesNotImportWhenApiReturnsNullResponse() {
        when(repository.count()).thenReturn(0L);

        stubRestClientChain();
        doReturn(null).when(responseSpec).body(PokemonTcgApiResponseDto.class);

        service.loadCardsOnStartup();

        verify(repository, never()).saveAll(any());
    }

    @Test
    void loadCardsOnStartup_doesNotImportWhenApiReturnsEmptyData() {
        when(repository.count()).thenReturn(0L);
        var emptyResponse = new PokemonTcgApiResponseDto(List.of(), 0, 1, 250);

        stubRestClientChain();
        doReturn(emptyResponse).when(responseSpec).body(PokemonTcgApiResponseDto.class);

        service.loadCardsOnStartup();

        verify(repository, never()).saveAll(any());
    }

    @Test
    void loadCardsOnStartup_handlesApiExceptionGracefully() {
        when(repository.count()).thenReturn(0L);

        stubRestClientChain();
        doReturn(null).when(responseSpec).body(PokemonTcgApiResponseDto.class);
        when(responseSpec.body(PokemonTcgApiResponseDto.class))
                .thenThrow(new RuntimeException("Connection timeout"));

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> service.loadCardsOnStartup());

        verify(repository, never()).saveAll(any());
    }

    // --- searchCards ---

//    @Test
//    void searchCards_returnsMatchingCards() throws Exception {
//        var card = buildCard("xy1-1", "Venusaur-EX");
//        var entity = new CardCacheEntity();
//        entity.setCardId(card.id());
//        entity.setCardData(objectMapper.writeValueAsString(card));
//
//        when(repository.searchWithFilters("Venusaur", null, null, null, 20, 0)).thenReturn(List.of(entity));
//
//        var result = service.searchCards("Venusaur", null, null, null, 0, 20);
//
//        assertThat(result).hasSize(1);
//        assertThat(result.get(0).id()).isEqualTo("xy1-1");
//        assertThat(result.get(0).name()).isEqualTo("Venusaur-EX");
//    }

    @Test
    void searchCards_returnsAllWhenNameIsNull() throws Exception {
        var card1 = buildCard("xy1-1", "Venusaur-EX");
        var card2 = buildCard("xy1-2", "Charmander");

        when(repository.searchWithFilters(null, null, null, null, 20, 0)).thenReturn(List.of(entityFor(card1), entityFor(card2)));

        var result = service.searchCards(null, null, null, null, 0, 20);

        assertThat(result).hasSize(2);
        assertThat(result).extracting("id").containsExactly("xy1-1", "xy1-2");
    }

    @Test
    void searchCards_returnsEmptyListWhenNoCardsMatch() {
        when(repository.searchWithFilters("NonExistent", null, null, null, 20, 0)).thenReturn(List.of());

        var result = service.searchCards("NonExistent", null, null, null, 0, 20);

        assertThat(result).isEmpty();
    }

    @Test
    void searchCards_calculatesOffsetFromPageAndSize() {
        // page=2, size=10 → offset=20
        when(repository.searchWithFilters(null, null, null, null, 10, 20)).thenReturn(List.of());

        service.searchCards(null, null, null, null, 2, 10);

        verify(repository).searchWithFilters(null, null, null, null, 10, 20);
    }

    // --- findCardById ---

    @Test
    void findCardById_returnsCardWhenFound() throws Exception {
        var card = buildCard("xy1-1", "Venusaur-EX");
        var entity = new CardCacheEntity();
        entity.setCardId("xy1-1");
        entity.setCardData(objectMapper.writeValueAsString(card));

        when(repository.findById("xy1-1")).thenReturn(java.util.Optional.of(entity));

        var result = service.findCardById("xy1-1");

        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo("xy1-1");
        assertThat(result.get().name()).isEqualTo("Venusaur-EX");
    }

    @Test
    void findCardById_returnsEmptyWhenNotFound() {
        when(repository.findById("unknown-id")).thenReturn(java.util.Optional.empty());

        var result = service.findCardById("unknown-id");

        assertThat(result).isEmpty();
    }

    // --- helpers ---

    private List<PokemonTcgCardDto> buildCardList(int count) {
        return java.util.stream.IntStream.rangeClosed(1, count)
                .mapToObj(i -> buildCard("xy1-" + i, "Card " + i))
                .toList();
    }

    private PokemonTcgCardDto buildCard(String id, String name) {
        return new PokemonTcgCardDto(
                id, name, "Pokémon", List.of("Basic"),
                "120", List.of("Grass"), null,
                List.of(), List.of(), List.of(), List.of(),
                List.of("Colorless"), "EX", null
        );
    }

    private CardCacheEntity entityFor(PokemonTcgCardDto card) throws Exception {
        var entity = new CardCacheEntity();
        entity.setCardId(card.id());
        entity.setCardData(objectMapper.writeValueAsString(card));
        return entity;
    }
}
