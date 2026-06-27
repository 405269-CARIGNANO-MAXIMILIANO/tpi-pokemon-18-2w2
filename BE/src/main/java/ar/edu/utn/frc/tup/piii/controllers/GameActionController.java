package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.request.GameActionRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.GameActionResponseDto;
import ar.edu.utn.frc.tup.piii.services.GameActionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * PTCG-107 — REST fallback for in-game actions.
 *
 * The primary channel for battle actions is WebSocket (STOMP via BattleWebSocketController).
 * This endpoint serves as a REST fallback for clients that cannot maintain a WebSocket
 * connection and for actions that don't require real-time broadcasting.
 *
 * POST /api/games/{gameId}/actions
 */
@RestController
@RequestMapping("/api/games")
@RequiredArgsConstructor
public class GameActionController {

    private final GameActionService gameActionService;

    @Operation(
            summary = "Submit a game action",
            description = "REST fallback for sending in-game actions. "
                    + "Returns 409 if it is not the authenticated player's turn. "
                    + "Returns 400 if the game does not exist or is not active.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200", description = "Action processed successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400", description = "Game not found or not in an active state"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409", description = "Not the player's turn")
    })
    @PostMapping("/{gameId}/actions")
    public ResponseEntity<ApiResponse<GameActionResponseDto>> postAction(
            @PathVariable UUID gameId,
            @Valid @RequestBody GameActionRequestDto request) {

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        GameActionResponseDto response = gameActionService.processAction(gameId, username, request);
        return ResponseEntity.ok(ApiResponse.of(response));
    }
}
