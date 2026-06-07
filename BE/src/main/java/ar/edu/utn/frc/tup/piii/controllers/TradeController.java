package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.trades.CreateTradeRequest;
import ar.edu.utn.frc.tup.piii.dtos.trades.TradeListResponse;
import ar.edu.utn.frc.tup.piii.dtos.trades.TradeResponse;
import ar.edu.utn.frc.tup.piii.services.TradeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/trades")
@RequiredArgsConstructor
@Tag(name = "Trades", description = "Card exchange between players")
public class TradeController {

    private final TradeService tradeService;

    @Operation(summary = "Get player trades", description = "Returns all trades (as offerer or receiver) for the authenticated player.")
    @GetMapping
    public ResponseEntity<ApiResponse<TradeListResponse>> getTrades(
            @RequestAttribute("playerId") UUID playerId) {
        return ResponseEntity.ok(ApiResponse.of(tradeService.getTradesForPlayer(playerId)));
    }

    @Operation(summary = "Create trade offer", description = "Creates a new PENDING trade offer. Requires player level >= 15.")
    @PostMapping
    public ResponseEntity<ApiResponse<TradeResponse>> createTrade(
            @RequestAttribute("playerId") UUID playerId,
            @Valid @RequestBody CreateTradeRequest request) {
        return ResponseEntity.ok(ApiResponse.of(tradeService.createTrade(playerId, request)));
    }

    @Operation(summary = "Accept trade", description = "Accepts a pending trade. Caller must be the receiver. Atomically swaps cards.")
    @PostMapping("/{id}/accept")
    public ResponseEntity<ApiResponse<TradeResponse>> acceptTrade(
            @PathVariable UUID id,
            @RequestAttribute("playerId") UUID playerId) {
        return ResponseEntity.ok(ApiResponse.of(tradeService.acceptTrade(id, playerId)));
    }

    @Operation(summary = "Reject trade", description = "Rejects a pending trade. Caller must be the receiver.")
    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<TradeResponse>> rejectTrade(
            @PathVariable UUID id,
            @RequestAttribute("playerId") UUID playerId) {
        return ResponseEntity.ok(ApiResponse.of(tradeService.rejectTrade(id, playerId)));
    }

    @Operation(summary = "Cancel trade", description = "Cancels a pending trade. Caller must be the offerer.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelTrade(
            @PathVariable UUID id,
            @RequestAttribute("playerId") UUID playerId) {
        tradeService.cancelTrade(id, playerId);
        return ResponseEntity.noContent().build();
    }
}
