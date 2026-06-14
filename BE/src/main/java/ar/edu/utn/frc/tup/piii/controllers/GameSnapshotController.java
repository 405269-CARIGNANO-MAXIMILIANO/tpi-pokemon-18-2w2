package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.response.StateSnapshotResponseDto;
import ar.edu.utn.frc.tup.piii.services.IStateSnapshotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST endpoints for game snapshot recovery (e.g. reconnection).
 */
@RestController
@RequestMapping("/api/v1/games")
@RequiredArgsConstructor
public class GameSnapshotController {

    private final IStateSnapshotService snapshotService;

    @Operation(summary = "Get latest snapshot for reconnection recovery",
            description = "Returns the most recent state snapshot for a game. Used by clients to recover state after disconnection.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Latest snapshot returned",
                    content = @Content(schema = @Schema(implementation = StateSnapshotResponseDto.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "No snapshot found for this game",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    @GetMapping("/{gameId}/snapshots/latest")
    public ResponseEntity<ApiResponse<StateSnapshotResponseDto>> getLatestSnapshot(
            @PathVariable UUID gameId) {
        return snapshotService.getLatestSnapshot(gameId)
                .map(dto -> ResponseEntity.ok(ApiResponse.of(dto)))
                .orElse(ResponseEntity.notFound().build());
    }
}
