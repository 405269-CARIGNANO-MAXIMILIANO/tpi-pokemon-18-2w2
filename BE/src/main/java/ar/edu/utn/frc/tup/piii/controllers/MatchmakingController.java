package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.request.BattleStartRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.MatchmakingStatusDto;
import ar.edu.utn.frc.tup.piii.services.MatchmakingService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Auto-queue PvP matchmaking.
 *
 * <p>POST /api/matchmaking/join — join the queue with a deck (returns WAITING or MATCHED).<br>
 * GET  /api/matchmaking/status — poll while waiting; returns MATCHED once an opponent is found.<br>
 * DELETE /api/matchmaking — leave the queue.</p>
 *
 * Player identity is resolved from the JWT via {@code @RequestAttribute("playerId")}.
 */
@RestController
@RequestMapping("/api/matchmaking")
@RequiredArgsConstructor
public class MatchmakingController {

    private final MatchmakingService matchmakingService;

    @Operation(summary = "Join the PvP matchmaking queue",
            description = "Pairs the player with a waiting opponent (MATCHED) or queues them (WAITING).")
    @PostMapping("/join")
    public ResponseEntity<ApiResponse<MatchmakingStatusDto>> join(
            @RequestAttribute("playerId") UUID playerId,
            @Valid @RequestBody BattleStartRequestDto request) {
        return ResponseEntity.ok(ApiResponse.of(matchmakingService.join(playerId, request.deckId())));
    }

    @Operation(summary = "Poll matchmaking status",
            description = "Returns MATCHED (with the gameId to join) once an opponent is found.")
    @GetMapping("/status")
    public ResponseEntity<ApiResponse<MatchmakingStatusDto>> status(
            @RequestAttribute("playerId") UUID playerId) {
        return ResponseEntity.ok(ApiResponse.of(matchmakingService.status(playerId)));
    }

    @Operation(summary = "Leave the matchmaking queue")
    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> cancel(
            @RequestAttribute("playerId") UUID playerId) {
        matchmakingService.cancel(playerId);
        return ResponseEntity.ok(ApiResponse.of(null));
    }
}
