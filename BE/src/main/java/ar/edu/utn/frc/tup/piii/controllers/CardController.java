package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for browsing the local Pokemon card cache.
 */
@Validated
@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardController {

    private final CardCacheService cardCacheService;

    @Operation(
            summary = "Search cached Pokemon cards",
            description = "Returns cards from the local cache. Supports filtering by name, supertype and rarity, with pagination."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Card list returned",
                    content = @Content(schema = @Schema(implementation = CardResponseDto.class))
            )
    })
    @GetMapping
    public ResponseEntity<ApiResponse<List<CardResponseDto>>> getCards(
            @Parameter(description = "Optional name fragment (case-insensitive)")
            @RequestParam(required = false) String name,
            @Parameter(description = "Filter by supertype (e.g. Pokémon, Trainer, Energy)")
            @RequestParam(required = false) String type,
            @Parameter(description = "Filter by energy type (e.g. Fire, Water, Grass)")
            @RequestParam(required = false) String energyType,
            @Parameter(description = "Filter by rarity (e.g. Common, Rare)")
            @RequestParam(required = false) String rarity,
            @Parameter(description = "Page number, zero-based")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1–100)")
            @RequestParam(defaultValue = "20") @Min(1) @Max(250) int size) {
        var cards = cardCacheService.searchCards(name, type, rarity, energyType, page, size);
        return ResponseEntity.ok(ApiResponse.of(cards));
    }
}
