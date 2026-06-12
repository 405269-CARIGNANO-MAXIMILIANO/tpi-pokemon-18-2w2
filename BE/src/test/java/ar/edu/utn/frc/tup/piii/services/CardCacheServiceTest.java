package ar.edu.utn.frc.tup.piii.services;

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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardCacheServiceTest {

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

    private CardCacheService service;
    private ObjectMapper objectMapper;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        service = new CardCacheService(repository, objectMapper, restClient);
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
    @SuppressWarnings("unchecked")
    void loadCardsOnStartup_importsWhenEmpty() {
        when(repository.count()).thenReturn(0L);

        var cards = buildCardList(146);
        var apiResponse = new PokemonTcgApiResponseDto(cards, 146, 1, 250);

        when(restClient.get()).thenReturn((RestClient.RequestHeadersUriSpec) requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString())).thenReturn((RestClient.RequestHeadersSpec) requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(PokemonTcgApiResponseDto.class)).thenReturn(apiResponse);

        service.loadCardsOnStartup();

        @SuppressWarnings("rawtypes")
        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(146);
    }

    // --- searchCards ---

    @Test
    void searchCards_returnsMatchingCards() throws Exception {
        var card = buildCard("xy1-1", "Venusaur-EX");
        var entity = new CardCacheEntity();
        entity.setCardId(card.id());
        entity.setCardData(objectMapper.writeValueAsString(card));

        when(repository.searchByName("Venusaur")).thenReturn(List.of(entity));

        var result = service.searchCards("Venusaur");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("xy1-1");
        assertThat(result.get(0).name()).isEqualTo("Venusaur-EX");
    }

    @Test
    void searchCards_returnsAllWhenNameIsNull() throws Exception {
        var card1 = buildCard("xy1-1", "Venusaur-EX");
        var card2 = buildCard("xy1-2", "Charmander");

        var entity1 = entityFor(card1);
        var entity2 = entityFor(card2);

        when(repository.searchByName(null)).thenReturn(List.of(entity1, entity2));

        var result = service.searchCards(null);

        assertThat(result).hasSize(2);
        assertThat(result).extracting("id").containsExactly("xy1-1", "xy1-2");
    }

    @Test
    @SuppressWarnings("unchecked")
    void loadCardsOnStartup_doesNotImportWhenApiReturnsNullResponse() {
        // Given
        when(repository.count()).thenReturn(0L);

        when(restClient.get()).thenReturn((RestClient.RequestHeadersUriSpec) requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString())).thenReturn((RestClient.RequestHeadersSpec) requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(PokemonTcgApiResponseDto.class)).thenReturn(null);

        // When
        service.loadCardsOnStartup();

        // Then — saveAll must not be called when response is null
        verify(repository, never()).saveAll(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void loadCardsOnStartup_doesNotImportWhenApiReturnsEmptyData() {
        // Given
        when(repository.count()).thenReturn(0L);
        var emptyResponse = new PokemonTcgApiResponseDto(List.of(), 0, 1, 250);

        when(restClient.get()).thenReturn((RestClient.RequestHeadersUriSpec) requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString())).thenReturn((RestClient.RequestHeadersSpec) requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(PokemonTcgApiResponseDto.class)).thenReturn(emptyResponse);

        // When
        service.loadCardsOnStartup();

        // Then
        verify(repository, never()).saveAll(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void loadCardsOnStartup_handlesApiExceptionGracefully() {
        // Given — API call throws a runtime exception
        when(repository.count()).thenReturn(0L);

        when(restClient.get()).thenReturn((RestClient.RequestHeadersUriSpec) requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString())).thenReturn((RestClient.RequestHeadersSpec) requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(PokemonTcgApiResponseDto.class))
                .thenThrow(new RuntimeException("Connection timeout"));

        // When — must not propagate the exception so the app starts normally
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> service.loadCardsOnStartup());

        // Then
        verify(repository, never()).saveAll(any());
    }

    @Test
    void loadCardsOnStartup_skipsWhenCacheHasExactly146Cards() {
        // Given — boundary: exactly at the minimum (146 == MINIMUM_CACHED_CARDS)
        when(repository.count()).thenReturn(146L);

        // When
        service.loadCardsOnStartup();

        // Then — already at minimum, no import needed
        verify(restClient, never()).get();
        verify(repository, never()).saveAll(any());
    }

    @Test
    void searchCards_returnsEmptyListWhenNoCardsMatch() {
        // Given
        when(repository.searchByName("NonExistent")).thenReturn(List.of());

        // When
        var result = service.searchCards("NonExistent");

        // Then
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
