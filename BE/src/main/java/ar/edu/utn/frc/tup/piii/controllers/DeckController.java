package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.deck.CreateDeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.deck.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.deck.UpdateDeckRequestDto;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST controller exposing the Deck Builder CRUD endpoints.
 *
 * <p>All endpoints require a valid Bearer token. The authenticated player's
 * ID is resolved from the JWT principal and passed to {@link DeckService},
 * which enforces ownership on every operation.
 *
 * <p>Base path: {@code /api/v1/players/{playerId}/decks}
 */
@RestController
@RequestMapping("/api/v1/players/{playerId}/decks")
@RequiredArgsConstructor
@Tag(name = "Decks", description = "Deck Builder — create, read, update and delete player decks")
public class DeckController {

    private final DeckService deckService;

    /**
     * Returns all decks owned by the given player, ordered newest first.
     *
     * @param playerId the UUID path parameter identifying the player
     * @return list of deck response DTOs wrapped in {@link ApiResponse}
     */
    @Operation(summary = "List player decks",
               description = "Returns all decks that belong to the given player, newest first.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200", description = "Decks retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401", description = "Unauthorized",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class)))
    })
    @GetMapping
    public ResponseEntity<ApiResponse<List<DeckResponseDto>>> listDecks(
            @PathVariable UUID playerId) {

        List<DeckResponseDto> decks = deckService.getDecksForPlayer(playerId);
        return ResponseEntity.ok(ApiResponse.of(decks));
    }

    /**
     * Returns a single deck by ID, verifying it belongs to the given player.
     *
     * @param playerId the UUID path parameter identifying the player
     * @param deckId   the UUID path parameter identifying the deck
     * @return the deck response DTO wrapped in {@link ApiResponse}
     */
    @Operation(summary = "Get a deck",
               description = "Returns a specific deck. Returns 404 if the deck does not exist "
                             + "or does not belong to the requesting player.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200", description = "Deck found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404", description = "Deck not found",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401", description = "Unauthorized",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class)))
    })
    @GetMapping("/{deckId}")
    public ResponseEntity<ApiResponse<DeckResponseDto>> getDeck(
            @PathVariable UUID playerId,
            @PathVariable UUID deckId) {

        DeckResponseDto deck = deckService.getDeck(deckId, playerId);
        return ResponseEntity.ok(ApiResponse.of(deck));
    }

    /**
     * Creates a new deck for the given player.
     *
     * <p>The deck is persisted even when validation fails (supporting work-in-progress
     * decks). The {@code valid} flag and {@code issues} in the response always reflect
     * the outcome of the validation rules.
     *
     * @param playerId the UUID path parameter identifying the player
     * @param request  the deck name and ordered list of card IDs
     * @return the created deck with HTTP 201
     */
    @Operation(summary = "Create a deck",
               description = "Creates a new deck. The deck is saved even when validation fails "
                             + "so players can save works in progress. Check the 'valid' flag "
                             + "and 'issues' in the response.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201", description = "Deck created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400", description = "Invalid request body",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404", description = "One or more card IDs not found in cache",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409", description = "Deck name already used by this player",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "422", description = "Player has reached the 25-deck limit",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class)))
    })
    @PostMapping
    public ResponseEntity<ApiResponse<DeckResponseDto>> createDeck(
            @PathVariable UUID playerId,
            @Valid @RequestBody CreateDeckRequestDto request) {

        DeckResponseDto created = deckService.createDeck(playerId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(created));
    }

    /**
     * Replaces the name and card list of an existing deck, then re-runs validation.
     *
     * @param playerId the UUID path parameter identifying the player
     * @param deckId   the UUID path parameter identifying the deck to update
     * @param request  the new name and replacement card list
     * @return the updated deck response DTO
     */
    @Operation(summary = "Update a deck",
               description = "Replaces the deck name and card list. Re-runs all validation rules "
                             + "and updates the 'valid' flag accordingly.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200", description = "Deck updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400", description = "Invalid request body",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404", description = "Deck or card not found",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409", description = "New deck name already used by this player",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class)))
    })
    @PutMapping("/{deckId}")
    public ResponseEntity<ApiResponse<DeckResponseDto>> updateDeck(
            @PathVariable UUID playerId,
            @PathVariable UUID deckId,
            @Valid @RequestBody UpdateDeckRequestDto request) {

        DeckResponseDto updated = deckService.updateDeck(deckId, playerId, request);
        return ResponseEntity.ok(ApiResponse.of(updated));
    }

    /**
     * Permanently deletes a deck belonging to the given player.
     *
     * @param playerId the UUID path parameter identifying the player
     * @param deckId   the UUID path parameter identifying the deck to delete
     * @return HTTP 204 No Content on success
     */
    @Operation(summary = "Delete a deck",
               description = "Permanently deletes the deck. Returns 404 if the deck does not "
                             + "exist or does not belong to the requesting player.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "204", description = "Deck deleted"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404", description = "Deck not found",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class)))
    })
    @DeleteMapping("/{deckId}")
    public ResponseEntity<Void> deleteDeck(
            @PathVariable UUID playerId,
            @PathVariable UUID deckId) {

        deckService.deleteDeck(deckId, playerId);
        return ResponseEntity.noContent().build();
    }
}
