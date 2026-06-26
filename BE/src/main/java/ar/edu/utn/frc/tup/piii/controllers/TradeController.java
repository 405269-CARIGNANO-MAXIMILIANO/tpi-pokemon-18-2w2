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
@Tag(name = "Trades", description = "Open card exchange between players")
public class TradeController {

    private final TradeService tradeService;

    @Operation(summary = "Get all open trades", description = "Returns all trades with status OPEN across all players.")
    @GetMapping("/open")
    public ResponseEntity<ApiResponse<TradeListResponse>> getAllOpenTrades() {
        return ResponseEntity.ok(ApiResponse.of(tradeService.getAllOpenTrades()));
    }

    @Operation(summary = "Get my open trades", description = "Returns the authenticated player's own open trades.")
    @GetMapping("/open/mine")
    public ResponseEntity<ApiResponse<TradeListResponse>> getMyOpenTrades(
            @RequestAttribute("playerId") UUID playerId) {
        return ResponseEntity.ok(ApiResponse.of(tradeService.getOpenTradesForPlayer(playerId)));
    }

    @Operation(summary = "Get trade history", description = "Returns all trades (any status) where the authenticated player participated as creator or accepter.")
    @GetMapping("/history")
    public ResponseEntity<ApiResponse<TradeListResponse>> getTradeHistory(
            @RequestAttribute("playerId") UUID playerId) {
        return ResponseEntity.ok(ApiResponse.of(tradeService.getTradeHistoryForPlayer(playerId)));
    }

    @Operation(summary = "Create open trade", description = "Creates a new OPEN trade. The creator must own the offered card. Max 3 open trades per player.")
    @PostMapping
    public ResponseEntity<ApiResponse<TradeResponse>> createTrade(
            @RequestAttribute("playerId") UUID playerId,
            @Valid @RequestBody CreateTradeRequest request) {
        return ResponseEntity.ok(ApiResponse.of(tradeService.createTrade(playerId, request)));
    }

    @Operation(summary = "Accept trade", description = "Accepts an open trade. The accepter must own the requested card. Cards are swapped atomically.")
    @PostMapping("/{id}/accept")
    public ResponseEntity<ApiResponse<TradeResponse>> acceptTrade(
            @PathVariable UUID id,
            @RequestAttribute("playerId") UUID playerId) {
        return ResponseEntity.ok(ApiResponse.of(tradeService.acceptTrade(id, playerId)));
    }

    @Operation(summary = "Cancel trade", description = "Cancels an open trade. Only the creator can cancel.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelTrade(
            @PathVariable UUID id,
            @RequestAttribute("playerId") UUID playerId) {
        tradeService.cancelTrade(id, playerId);
        return ResponseEntity.noContent().build();
    }
}
