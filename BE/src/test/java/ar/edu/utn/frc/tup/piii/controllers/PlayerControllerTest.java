package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerCollectionCardDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.exception.GlobalExceptionHandler;
import ar.edu.utn.frc.tup.piii.services.MissionService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("PlayerController")
class PlayerControllerTest {

    @Mock private PlayerService playerService;
    @Mock private MissionService missionService;

    @InjectMocks private PlayerController playerController;

    private MockMvc mockMvc;
    private PlayerProfileResponseDto profile;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(playerController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("ash", null));

        profile = new PlayerProfileResponseDto(
                UUID.randomUUID(), "ash", "ash@pokemon.com",
                null, LocalDateTime.now(), 750, "Silver", 200);
    }

    @Nested
    @DisplayName("GET /api/players/me/cards")
    class GetMyCards {

        @Test
        @DisplayName("should return 200 with the player's card collection")
        void shouldReturnCollection() throws Exception {
            // Arrange
            CardResponseDto card = new CardResponseDto(
                    "xy1-1", "Charmander", "Pokémon", List.of("Basic"),
                    "60", List.of("Fire"), null, null, null, null, null, null, "Common", null);
            List<PlayerCollectionCardDto> collection = List.of(
                    new PlayerCollectionCardDto(card, 3));

            when(playerService.getPlayerProfile("ash")).thenReturn(profile);
            when(playerService.getPlayerCollection(profile.id())).thenReturn(collection);

            // Act & Assert
            mockMvc.perform(get("/api/players/me/cards"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].card.id").value("xy1-1"))
                    .andExpect(jsonPath("$.data[0].card.name").value("Charmander"))
                    .andExpect(jsonPath("$.data[0].quantity").value(3));
        }

        @Test
        @DisplayName("should return 200 with empty array when player owns no cards")
        void shouldReturnEmptyCollection() throws Exception {
            // Arrange
            when(playerService.getPlayerProfile("ash")).thenReturn(profile);
            when(playerService.getPlayerCollection(profile.id())).thenReturn(Collections.emptyList());

            // Act & Assert
            mockMvc.perform(get("/api/players/me/cards"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data").isEmpty());
        }

        @Test
        @DisplayName("should return multiple cards with correct quantities")
        void shouldReturnMultipleCards() throws Exception {
            // Arrange
            CardResponseDto card1 = new CardResponseDto(
                    "xy1-1", "Charmander", "Pokémon", null,
                    "60", List.of("Fire"), null, null, null, null, null, null, "Common", null);
            CardResponseDto card2 = new CardResponseDto(
                    "xy1-2", "Professor Oak", "Trainer", List.of("Supporter"),
                    null, null, null, null, null, null, null, null, "Uncommon", null);

            List<PlayerCollectionCardDto> collection = List.of(
                    new PlayerCollectionCardDto(card1, 2),
                    new PlayerCollectionCardDto(card2, 1));

            when(playerService.getPlayerProfile("ash")).thenReturn(profile);
            when(playerService.getPlayerCollection(profile.id())).thenReturn(collection);

            // Act & Assert
            mockMvc.perform(get("/api/players/me/cards"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(2))
                    .andExpect(jsonPath("$.data[0].quantity").value(2))
                    .andExpect(jsonPath("$.data[1].card.supertype").value("Trainer"))
                    .andExpect(jsonPath("$.data[1].quantity").value(1));
        }
    }
}
