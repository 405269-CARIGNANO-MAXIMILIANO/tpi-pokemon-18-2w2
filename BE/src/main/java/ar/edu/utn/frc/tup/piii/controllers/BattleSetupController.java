package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.request.BattleStartRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.BattleStartResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.services.FieldSetupService;
import ar.edu.utn.frc.tup.piii.services.GameBootstrapService;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * PTCG-20 — REST endpoints for battle initialisation.
 *
 * GET  /api/battles/decks  — returns all valid decks available to the authenticated player.
 * POST /api/battles/start  — starts a battle with the selected deck.
 *
 * Player identity is resolved from the JWT token via @RequestAttribute("playerId"),
 * injected by JwtAuthFilter (same pattern as PlayerController).
 */
@RestController
@RequestMapping("/api/battles")
@RequiredArgsConstructor
public class BattleSetupController {

    private final FieldSetupService fieldSetupService;
    private final GameBootstrapService gameBootstrapService;
    private final GameEngineService gameEngineService;

    /**
     * Returns all valid decks (is_valid = true) owned by the authenticated player.
     * Only valid decks may be used to start a battle.
     */
    @Operation(
            summary = "Get valid decks available for battle",
            description = "Returns all decks marked as valid (is_valid=true) for the authenticated player.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200", description = "List of valid decks returned successfully")
    })
    @GetMapping("/decks")
    public ResponseEntity<ApiResponse<List<DeckResponseDto>>> getValidDecks(
            @RequestAttribute("playerId") UUID playerId) {

        List<DeckEntity> decks = fieldSetupService.getValidDecks(playerId);
        List<DeckResponseDto> dtos = decks.stream().map(this::toDto).toList();
        return ResponseEntity.ok(ApiResponse.of(dtos));
    }

    /**
     * Starts a solo battle with the selected deck.
     *
     * Validates:
     * - The deck exists and belongs to the player
     * - The deck has is_valid = true
     * - The player's progress has solo_mode_unlocked = true (requires level >= 3)
     *
     * Body: { "deckId": "uuid" }
     */
    @Operation(
            summary = "Start a solo battle",
            description = "Validates the selected deck and starts a new solo game. "
                    + "Requires solo_mode_unlocked (level >= 3). "
                    + "Returns the created gameId and initial game state.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201", description = "Battle started successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid deck, deck not valid, or battle mode not unlocked")
    })
    @PostMapping("/start")
    public ResponseEntity<ApiResponse<BattleStartResponseDto>> startBattle(
            @RequestAttribute("playerId") UUID playerId,
            @Valid @RequestBody BattleStartRequestDto request) {

        UUID existingGameId = gameEngineService.findLiveActiveGameId(playerId).orElse(null);
        if (existingGameId != null) {
            BattleStartResponseDto body = new BattleStartResponseDto(
                    existingGameId,
                    "ACTIVE",
                    playerId,
                    GameBootstrapService.AI_OPPONENT_ID,
                    "Partida activa existente reconectada."
            );
            return ResponseEntity.ok(ApiResponse.of(body));
        }

        DeckEntity deck = fieldSetupService.selectDeckForBattle(
                playerId, request.deckId(), true);

        UUID opponentId = GameBootstrapService.AI_OPPONENT_ID;
        UUID gameId = gameBootstrapService.startSoloGame(playerId, deck);

        BattleStartResponseDto body = new BattleStartResponseDto(
                gameId,
                "ACTIVE",
                playerId,
                opponentId,
                "Batalla iniciada. Mazo '" + deck.getName() + "' seleccionado. "
                        + "Esperando confirmación de configuración inicial."
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(body));
    }

    private DeckResponseDto toDto(DeckEntity deck) {
        return new DeckResponseDto(
                deck.getId(),
                deck.getName(),
                deck.getCardCount(),
                deck.getEnergyTypeCount(),
                deck.isValid(),
                deck.getCards()
        );
    }
}
