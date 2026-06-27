package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.request.GameActionRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.GameActionResponseDto;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.exception.GlobalExceptionHandler;
import ar.edu.utn.frc.tup.piii.exception.NotYourTurnException;
import ar.edu.utn.frc.tup.piii.services.GameActionService;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("GameActionController")
class GameActionControllerTest {

    private static final String BASE_URL = "/api/games/{gameId}/actions";

    @Mock
    private GameActionService gameActionService;

    @InjectMocks
    private GameActionController gameActionController;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(gameActionController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("ash", null));
    }

    @Nested
    @DisplayName("POST /api/games/{gameId}/actions")
    class PostAction {

        @Test
        @DisplayName("should return 200 when action is processed successfully")
        void shouldReturn200OnSuccess() throws Exception {
            UUID gameId = UUID.randomUUID();
            GameActionRequestDto request = new GameActionRequestDto(ActionTypeEnum.END_TURN, null, null, null);

            GameActionResponseDto response = new GameActionResponseDto(
                    UUID.randomUUID(), gameId, ActionTypeEnum.END_TURN,
                    true, null, null, Instant.now().toString());

            when(gameActionService.processAction(eq(gameId), eq("ash"), any()))
                    .thenReturn(response);

            mockMvc.perform(post(BASE_URL, gameId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.type").value("END_TURN"))
                    .andExpect(jsonPath("$.data.success").value(true));
        }

        @Test
        @DisplayName("should return 200 with USE_ATTACK action")
        void shouldReturn200OnAttack() throws Exception {
            UUID gameId = UUID.randomUUID();
            GameActionRequestDto request = new GameActionRequestDto(
                    ActionTypeEnum.USE_ATTACK, null, null, "Quick Attack");

            GameActionResponseDto response = new GameActionResponseDto(
                    UUID.randomUUID(), gameId, ActionTypeEnum.USE_ATTACK,
                    true, null, null, Instant.now().toString());

            when(gameActionService.processAction(eq(gameId), eq("ash"), any()))
                    .thenReturn(response);

            mockMvc.perform(post(BASE_URL, gameId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.type").value("USE_ATTACK"));
        }

        @Test
        @DisplayName("should return 409 when it is not the player's turn")
        void shouldReturn409WhenNotPlayerTurn() throws Exception {
            UUID gameId = UUID.randomUUID();
            GameActionRequestDto request = new GameActionRequestDto(
                    ActionTypeEnum.END_TURN, null, null, null);

            when(gameActionService.processAction(eq(gameId), eq("ash"), any()))
                    .thenThrow(new NotYourTurnException("NOT_YOUR_TURN"));

            mockMvc.perform(post(BASE_URL, gameId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("should return 400 when game is not found or not active")
        void shouldReturn400WhenGameNotFound() throws Exception {
            UUID gameId = UUID.randomUUID();
            GameActionRequestDto request = new GameActionRequestDto(
                    ActionTypeEnum.END_TURN, null, null, null);

            when(gameActionService.processAction(eq(gameId), eq("ash"), any()))
                    .thenThrow(new IllegalArgumentException("Game not found in active session"));

            mockMvc.perform(post(BASE_URL, gameId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("should return 400 when action type is missing")
        void shouldReturn400WhenActionTypeIsMissing() throws Exception {
            UUID gameId = UUID.randomUUID();
            String invalidBody = "{\"cardId\":\"xy1-1\"}";

            mockMvc.perform(post(BASE_URL, gameId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidBody))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("should return 400 when request body is empty")
        void shouldReturn400WhenBodyIsEmpty() throws Exception {
            UUID gameId = UUID.randomUUID();

            mockMvc.perform(post(BASE_URL, gameId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }
    }
}
