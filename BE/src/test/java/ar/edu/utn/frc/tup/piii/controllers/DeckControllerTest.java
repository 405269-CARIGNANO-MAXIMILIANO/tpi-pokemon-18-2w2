package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.deck.CreateDeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.deck.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.deck.UpdateDeckRequestDto;
import ar.edu.utn.frc.tup.piii.exception.CardNotFoundException;
import ar.edu.utn.frc.tup.piii.exception.DeckNameAlreadyExistsException;
import ar.edu.utn.frc.tup.piii.exception.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.exception.GlobalExceptionHandler;
import ar.edu.utn.frc.tup.piii.exception.MaxDecksReachedException;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit tests for {@link DeckController}.
 *
 * <p>Uses {@link MockMvcBuilders#standaloneSetup} to test the controller
 * in isolation without loading the full Spring Security filter chain.
 * All service calls are mocked.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DeckController")
class DeckControllerTest {

    private static final String BASE_URL = "/api/v1/players/{playerId}/decks";

    @Mock
    private DeckService deckService;

    @InjectMocks
    private DeckController deckController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(deckController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    // ── GET /decks ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /decks — listDecks")
    class ListDecks {

        @Test
        @DisplayName("should return 200 with deck list for the player")
        void shouldReturn200WithDeckList() throws Exception {
            // Given
            UUID playerId = UUID.randomUUID();
            DeckResponseDto deck = buildDeckResponse(UUID.randomUUID(), playerId, "My Deck", true);
            when(deckService.getDecksForPlayer(playerId)).thenReturn(List.of(deck));

            // When / Then
            mockMvc.perform(get(BASE_URL, playerId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data[0].name").value("My Deck"));
        }

        @Test
        @DisplayName("should return 200 with empty list when player has no decks")
        void shouldReturn200WithEmptyList() throws Exception {
            // Given
            UUID playerId = UUID.randomUUID();
            when(deckService.getDecksForPlayer(playerId)).thenReturn(Collections.emptyList());

            // When / Then
            mockMvc.perform(get(BASE_URL, playerId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isEmpty());
        }
    }

    // ── GET /decks/{deckId} ───────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /decks/{deckId} — getDeck")
    class GetDeck {

        @Test
        @DisplayName("should return 200 with deck when found and owned")
        void shouldReturn200WhenDeckFound() throws Exception {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            DeckResponseDto deck = buildDeckResponse(deckId, playerId, "Champion Deck", true);
            when(deckService.getDeck(deckId, playerId)).thenReturn(deck);

            // When / Then
            mockMvc.perform(get(BASE_URL + "/{deckId}", playerId, deckId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.name").value("Champion Deck"))
                    .andExpect(jsonPath("$.data.valid").value(true));
        }

        @Test
        @DisplayName("should return 404 when deck is not found")
        void shouldReturn404WhenDeckNotFound() throws Exception {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            when(deckService.getDeck(deckId, playerId))
                    .thenThrow(new DeckNotFoundException(deckId, playerId));

            // When / Then
            mockMvc.perform(get(BASE_URL + "/{deckId}", playerId, deckId))
                    .andExpect(status().isNotFound());
        }
    }

    // ── POST /decks ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /decks — createDeck")
    class CreateDeck {

        @Test
        @DisplayName("should return 201 with created deck when request is valid")
        void shouldReturn201WithCreatedDeck() throws Exception {
            // Given
            UUID playerId = UUID.randomUUID();
            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("New Deck")
                    .cardIds(buildCardIdList(60))
                    .build();

            DeckResponseDto response = buildDeckResponse(UUID.randomUUID(), playerId, "New Deck", true);
            when(deckService.createDeck(eq(playerId), any())).thenReturn(response);

            // When / Then
            mockMvc.perform(post(BASE_URL, playerId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.name").value("New Deck"));
        }

        @Test
        @DisplayName("should return 409 when deck name is already taken")
        void shouldReturn409WhenDeckNameIsTaken() throws Exception {
            // Given
            UUID playerId = UUID.randomUUID();
            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("Existing Deck")
                    .cardIds(buildCardIdList(60))
                    .build();
            when(deckService.createDeck(eq(playerId), any()))
                    .thenThrow(new DeckNameAlreadyExistsException("Existing Deck"));

            // When / Then
            mockMvc.perform(post(BASE_URL, playerId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("should return 422 when player has reached the 25-deck limit")
        void shouldReturn422WhenPlayerReachesMaxDecks() throws Exception {
            // Given
            UUID playerId = UUID.randomUUID();
            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("One More Deck")
                    .cardIds(buildCardIdList(60))
                    .build();
            when(deckService.createDeck(eq(playerId), any()))
                    .thenThrow(new MaxDecksReachedException());

            // When / Then
            mockMvc.perform(post(BASE_URL, playerId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isUnprocessableEntity());
        }

        @Test
        @DisplayName("should return 400 when request body is missing required fields")
        void shouldReturn400WhenRequestBodyIsInvalid() throws Exception {
            // Given — name is blank, which violates @NotBlank
            UUID playerId = UUID.randomUUID();
            String invalidBody = "{\"name\":\"\",\"cardIds\":[]}";

            // When / Then
            mockMvc.perform(post(BASE_URL, playerId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidBody))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("should return 404 when a card ID in the list is not found")
        void shouldReturn404WhenCardNotFound() throws Exception {
            UUID playerId = UUID.randomUUID();
            CreateDeckRequestDto request = CreateDeckRequestDto.builder()
                    .name("Mystery Deck")
                    .cardIds(List.of("unknown-card"))
                    .build();
            when(deckService.createDeck(eq(playerId), any()))
                    .thenThrow(new CardNotFoundException("unknown-card"));

            mockMvc.perform(post(BASE_URL, playerId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound());
        }
    }

    // ── PUT /decks/{deckId} ───────────────────────────────────────────────────

    @Nested
    @DisplayName("PUT /decks/{deckId} — updateDeck")
    class UpdateDeck {

        @Test
        @DisplayName("should return 200 with updated deck")
        void shouldReturn200WithUpdatedDeck() throws Exception {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            UpdateDeckRequestDto request = UpdateDeckRequestDto.builder()
                    .name("Updated Deck")
                    .cardIds(buildCardIdList(60))
                    .build();
            DeckResponseDto response = buildDeckResponse(deckId, playerId, "Updated Deck", true);
            when(deckService.updateDeck(eq(deckId), eq(playerId), any())).thenReturn(response);

            // When / Then
            mockMvc.perform(put(BASE_URL + "/{deckId}", playerId, deckId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.name").value("Updated Deck"));
        }

        @Test
        @DisplayName("should return 404 when deck is not found")
        void shouldReturn404WhenDeckNotFound() throws Exception {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            UpdateDeckRequestDto request = UpdateDeckRequestDto.builder()
                    .name("Ghost Deck")
                    .cardIds(buildCardIdList(60))
                    .build();
            when(deckService.updateDeck(eq(deckId), eq(playerId), any()))
                    .thenThrow(new DeckNotFoundException(deckId, playerId));

            // When / Then
            mockMvc.perform(put(BASE_URL + "/{deckId}", playerId, deckId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("should return 409 when updated name is already taken")
        void shouldReturn409WhenUpdatedNameIsTaken() throws Exception {
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            UpdateDeckRequestDto request = UpdateDeckRequestDto.builder()
                    .name("Taken Name")
                    .cardIds(buildCardIdList(60))
                    .build();
            when(deckService.updateDeck(eq(deckId), eq(playerId), any()))
                    .thenThrow(new DeckNameAlreadyExistsException("Taken Name"));

            mockMvc.perform(put(BASE_URL + "/{deckId}", playerId, deckId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("should return 404 when a card ID in the update list is not found")
        void shouldReturn404WhenCardNotFoundOnUpdate() throws Exception {
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            UpdateDeckRequestDto request = UpdateDeckRequestDto.builder()
                    .name("Deck")
                    .cardIds(List.of("ghost-card"))
                    .build();
            when(deckService.updateDeck(eq(deckId), eq(playerId), any()))
                    .thenThrow(new CardNotFoundException("ghost-card"));

            mockMvc.perform(put(BASE_URL + "/{deckId}", playerId, deckId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound());
        }
    }

    // ── DELETE /decks/{deckId} ────────────────────────────────────────────────

    @Nested
    @DisplayName("DELETE /decks/{deckId} — deleteDeck")
    class DeleteDeck {

        @Test
        @DisplayName("should return 204 when deck is deleted successfully")
        void shouldReturn204WhenDeckDeleted() throws Exception {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();

            // When / Then
            mockMvc.perform(delete(BASE_URL + "/{deckId}", playerId, deckId))
                    .andExpect(status().isNoContent());

            verify(deckService).deleteDeck(deckId, playerId);
        }

        @Test
        @DisplayName("should return 404 when deck is not found")
        void shouldReturn404WhenDeckNotFound() throws Exception {
            // Given
            UUID playerId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            doThrow(new DeckNotFoundException(deckId, playerId))
                    .when(deckService).deleteDeck(deckId, playerId);

            // When / Then
            mockMvc.perform(delete(BASE_URL + "/{deckId}", playerId, deckId))
                    .andExpect(status().isNotFound());
        }
    }

    // ── Test fixtures ─────────────────────────────────────────────────────────

    private DeckResponseDto buildDeckResponse(UUID id, UUID playerId, String name, boolean valid) {
        return DeckResponseDto.builder()
                .id(id)
                .playerId(playerId)
                .name(name)
                .cardIds(buildCardIdList(60))
                .cardCount(60)
                .energyTypeCount(1)
                .valid(valid)
                .issues(Collections.emptyList())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private List<String> buildCardIdList(int size) {
        return java.util.stream.IntStream.range(0, size)
                .mapToObj(i -> "xy1-" + (i + 1))
                .toList();
    }
}
