package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.pack.FreePackStatusResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackHistoryEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PendingPackDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.enums.PackType;
import ar.edu.utn.frc.tup.piii.exception.FreePackNotAvailableException;
import ar.edu.utn.frc.tup.piii.exception.GlobalExceptionHandler;
import ar.edu.utn.frc.tup.piii.exception.InsufficientCreditsException;
import ar.edu.utn.frc.tup.piii.exception.PackNotFoundException;
import ar.edu.utn.frc.tup.piii.services.FreePackCooldownService;
import ar.edu.utn.frc.tup.piii.services.PackService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("PackController")
class PackControllerTest {

    @Mock private PackService packService;
    @Mock private FreePackCooldownService freePackCooldownService;
    @Mock private PlayerService playerService;

    @InjectMocks
    private PackController packController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private static final String USERNAME = "trainer";
    private static final UUID PLAYER_ID  = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(packController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        // Authenticate the security context so resolvePlayerId() works
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(USERNAME, null, List.of()));

        PlayerProfileResponseDto profile = new PlayerProfileResponseDto(
                PLAYER_ID, USERNAME, "trainer@test.com", null, LocalDateTime.now(), 0, "Bronze", 200);
        when(playerService.getPlayerProfile(USERNAME)).thenReturn(profile);
    }

    // ── GET /pending ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/packs/pending")
    class GetPending {

        @Test
        @DisplayName("returns 200 with list of pending packs")
        void returnsPendingPacks() throws Exception {
            PendingPackDto dto = new PendingPackDto(UUID.randomUUID(), PackType.WELCOME, LocalDateTime.now());
            when(packService.getPendingPacks(PLAYER_ID)).thenReturn(List.of(dto));

            mockMvc.perform(get("/api/packs/pending"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].packType").value("WELCOME"));
        }

        @Test
        @DisplayName("returns 200 with empty list when no pending packs")
        void returnsEmptyList() throws Exception {
            when(packService.getPendingPacks(PLAYER_ID)).thenReturn(List.of());

            mockMvc.perform(get("/api/packs/pending"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isEmpty());
        }
    }

    // ── POST /{packId}/open ────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/packs/{packId}/open")
    class OpenPack {

        @Test
        @DisplayName("returns 200 with PackOpenResponseDto on success")
        void returnsOpenedPack() throws Exception {
            UUID packId = UUID.randomUUID();
            PackOpenResponseDto dto = new PackOpenResponseDto(packId, PackType.BASIC, List.of(), LocalDateTime.now());
            when(packService.openPendingPack(PLAYER_ID, packId)).thenReturn(dto);

            mockMvc.perform(post("/api/packs/{packId}/open", packId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.packId").value(packId.toString()));
        }

        @Test
        @DisplayName("returns 404 when pack is not found")
        void returns404WhenPackNotFound() throws Exception {
            UUID packId = UUID.randomUUID();
            when(packService.openPendingPack(PLAYER_ID, packId))
                    .thenThrow(new PackNotFoundException(packId, PLAYER_ID));

            mockMvc.perform(post("/api/packs/{packId}/open", packId))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("returns 500 when pack is already opened")
        void returns500WhenAlreadyOpened() throws Exception {
            UUID packId = UUID.randomUUID();
            when(packService.openPendingPack(PLAYER_ID, packId))
                    .thenThrow(new IllegalStateException("Pack already opened"));

            mockMvc.perform(post("/api/packs/{packId}/open", packId))
                    .andExpect(status().isInternalServerError());
        }
    }

    // ── POST /claim/free ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/packs/claim/free")
    class ClaimFree {

        @Test
        @DisplayName("returns 200 with the pending free pack")
        void returnsFreePack() throws Exception {
            PendingPackDto dto = new PendingPackDto(UUID.randomUUID(), PackType.FREE, LocalDateTime.now());
            when(packService.claimFreePack(PLAYER_ID)).thenReturn(dto);

            mockMvc.perform(post("/api/packs/claim/free"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.packType").value("FREE"));
        }

        @Test
        @DisplayName("returns 422 when cooldown is still active")
        void returns422WhenCooldownActive() throws Exception {
            when(packService.claimFreePack(PLAYER_ID))
                    .thenThrow(new FreePackNotAvailableException(300));

            mockMvc.perform(post("/api/packs/claim/free"))
                    .andExpect(status().isUnprocessableEntity());
        }
    }

    // ── POST /purchase/basic ───────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/packs/purchase/basic")
    class PurchaseBasic {

        @Test
        @DisplayName("returns 200 with the pending basic pack")
        void returnsBasicPack() throws Exception {
            PendingPackDto dto = new PendingPackDto(UUID.randomUUID(), PackType.BASIC, LocalDateTime.now());
            when(packService.purchasePack(PLAYER_ID, PackType.BASIC)).thenReturn(dto);

            mockMvc.perform(post("/api/packs/purchase/basic"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.packType").value("BASIC"));
        }

        @Test
        @DisplayName("returns 422 when player does not have enough credits")
        void returns422WhenInsufficientCredits() throws Exception {
            when(packService.purchasePack(PLAYER_ID, PackType.BASIC))
                    .thenThrow(new InsufficientCreditsException(100, 50));

            mockMvc.perform(post("/api/packs/purchase/basic"))
                    .andExpect(status().isUnprocessableEntity());
        }
    }

    // ── POST /purchase/advanced ────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/packs/purchase/advanced")
    class PurchaseAdvanced {

        @Test
        @DisplayName("returns 200 with the pending advanced pack")
        void returnsAdvancedPack() throws Exception {
            PendingPackDto dto = new PendingPackDto(UUID.randomUUID(), PackType.ADVANCED, LocalDateTime.now());
            when(packService.purchasePack(PLAYER_ID, PackType.ADVANCED)).thenReturn(dto);

            mockMvc.perform(post("/api/packs/purchase/advanced"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.packType").value("ADVANCED"));
        }

        @Test
        @DisplayName("returns 422 when player does not have enough credits")
        void returns422WhenInsufficientCredits() throws Exception {
            when(packService.purchasePack(PLAYER_ID, PackType.ADVANCED))
                    .thenThrow(new InsufficientCreditsException(175, 50));

            mockMvc.perform(post("/api/packs/purchase/advanced"))
                    .andExpect(status().isUnprocessableEntity());
        }
    }

    // ── GET /free/status ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/packs/free/status")
    class FreeStatus {

        @Test
        @DisplayName("returns 200 with available=true when cooldown has expired")
        void returnsAvailableStatus() throws Exception {
            when(freePackCooldownService.getStatus(PLAYER_ID))
                    .thenReturn(new FreePackStatusResponseDto(true, 0, null));

            mockMvc.perform(get("/api/packs/free/status"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.available").value(true))
                    .andExpect(jsonPath("$.data.minutesRemaining").value(0));
        }

        @Test
        @DisplayName("returns 200 with available=false and minutesRemaining when cooldown is active")
        void returnsActiveStatus() throws Exception {
            LocalDateTime nextAt = LocalDateTime.now().plusHours(5);
            when(freePackCooldownService.getStatus(PLAYER_ID))
                    .thenReturn(new FreePackStatusResponseDto(false, 300, nextAt));

            mockMvc.perform(get("/api/packs/free/status"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.available").value(false))
                    .andExpect(jsonPath("$.data.minutesRemaining").value(300));
        }
    }

    // ── GET /history ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/packs/history")
    class GetHistory {

        @Test
        @DisplayName("returns 200 with list of opened packs")
        void returnsHistory() throws Exception {
            PackHistoryEntryDto dto = new PackHistoryEntryDto(
                    UUID.randomUUID(), PackType.ADVANCED, List.of(), LocalDateTime.now());
            when(packService.getHistory(PLAYER_ID)).thenReturn(List.of(dto));

            mockMvc.perform(get("/api/packs/history"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].packType").value("ADVANCED"));
        }

        @Test
        @DisplayName("returns 200 with empty list when no history")
        void returnsEmptyHistory() throws Exception {
            when(packService.getHistory(PLAYER_ID)).thenReturn(List.of());

            mockMvc.perform(get("/api/packs/history"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isEmpty());
        }
    }
}
