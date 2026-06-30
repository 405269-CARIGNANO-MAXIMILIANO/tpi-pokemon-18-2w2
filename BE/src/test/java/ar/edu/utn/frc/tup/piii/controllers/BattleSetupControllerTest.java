package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.request.BattleStartRequestDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.exception.GlobalExceptionHandler;
import ar.edu.utn.frc.tup.piii.services.FieldSetupService;
import ar.edu.utn.frc.tup.piii.services.GameBootstrapService;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("BattleSetupController")
class BattleSetupControllerTest {

    @Mock private FieldSetupService fieldSetupService;
    @Mock private GameBootstrapService gameBootstrapService;
    @Mock private GameEngineService gameEngineService;

    @InjectMocks
    private BattleSetupController controller;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private UUID playerId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        playerId = UUID.randomUUID();
    }

    // ── GET /api/battles/decks ─────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/battles/decks")
    class GetDecks {

        @Test
        @DisplayName("should return 200 with list of decks")
        void shouldReturn200WithDecks() throws Exception {
            DeckEntity deck = new DeckEntity();
            deck.setId(UUID.randomUUID());
            deck.setName("Fire Deck");
            deck.setValid(true);
            when(fieldSetupService.getValidDecks(playerId)).thenReturn(List.of(deck));

            mockMvc.perform(get("/api/battles/decks")
                            .requestAttr("playerId", playerId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray());
        }
    }

    // ── POST /api/battles/start ────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/battles/start")
    class StartBattle {

        @Test
        @DisplayName("should return 200 when player already has a live game")
        void shouldReturn200WhenExistingGame() throws Exception {
            UUID existingGameId = UUID.randomUUID();
            UUID deckId = UUID.randomUUID();
            BattleStartRequestDto request = new BattleStartRequestDto(deckId);

            when(gameEngineService.findLiveActiveGameId(playerId))
                    .thenReturn(Optional.of(existingGameId));

            mockMvc.perform(post("/api/battles/start")
                            .requestAttr("playerId", playerId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.gameId").value(existingGameId.toString()))
                    .andExpect(jsonPath("$.data.gameState").value("ACTIVE"));
        }

        @Test
        @DisplayName("should return 201 when starting a new game")
        void shouldReturn201WhenNewGame() throws Exception {
            UUID deckId = UUID.randomUUID();
            UUID newGameId = UUID.randomUUID();
            BattleStartRequestDto request = new BattleStartRequestDto(deckId);
            DeckEntity deck = new DeckEntity();
            deck.setId(deckId);
            deck.setName("Water Deck");
            deck.setValid(true);

            when(gameEngineService.findLiveActiveGameId(playerId)).thenReturn(Optional.empty());
            when(fieldSetupService.selectDeckForBattle(eq(playerId), eq(deckId), eq(true))).thenReturn(deck);
            when(gameBootstrapService.startSoloGame(eq(playerId), eq(deck))).thenReturn(newGameId);

            mockMvc.perform(post("/api/battles/start")
                            .requestAttr("playerId", playerId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.gameId").value(newGameId.toString()))
                    .andExpect(jsonPath("$.data.gameState").value("ACTIVE"));
        }

        @Test
        @DisplayName("should return 400 when deckId is missing")
        void shouldReturn400WhenDeckIdMissing() throws Exception {
            mockMvc.perform(post("/api/battles/start")
                            .requestAttr("playerId", playerId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }
    }
}
