package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.pack.FreePackStatusResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackHistoryEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PendingPackDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.enums.PackType;
import ar.edu.utn.frc.tup.piii.services.FreePackCooldownService;
import ar.edu.utn.frc.tup.piii.services.PackService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/packs")
@RequiredArgsConstructor
@Tag(name = "Packs", description = "Pack granting, purchasing, opening and history")
public class PackController {

    private final PackService packService;
    private final FreePackCooldownService freePackCooldownService;
    private final PlayerService playerService;

    @Operation(summary = "Get pending packs", description = "Returns all packs granted but not yet opened by the player.")
    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<List<PendingPackDto>>> getPendingPacks() {
        UUID playerId = resolvePlayerId();
        return ResponseEntity.ok(ApiResponse.of(packService.getPendingPacks(playerId)));
    }

    @Operation(summary = "Open a pending pack", description = "Opens the specified pack, selects random cards and adds them to the player's collection.")
    @PostMapping("/{packId}/open")
    public ResponseEntity<ApiResponse<PackOpenResponseDto>> openPack(@PathVariable UUID packId) {
        UUID playerId = resolvePlayerId();
        return ResponseEntity.ok(ApiResponse.of(packService.openPendingPack(playerId, packId)));
    }

    @Operation(summary = "Claim free pack", description = "Claims the daily free pack (cooldown: 12 hours). Returns the pending pack.")
    @PostMapping("/claim/free")
    public ResponseEntity<ApiResponse<PendingPackDto>> claimFreePack() {
        UUID playerId = resolvePlayerId();
        return ResponseEntity.ok(ApiResponse.of(packService.claimFreePack(playerId)));
    }

    @Operation(summary = "Purchase basic pack", description = "Purchases a BASIC pack for 100 credits. Returns the pending pack.")
    @PostMapping("/purchase/basic")
    public ResponseEntity<ApiResponse<PendingPackDto>> purchaseBasic() {
        UUID playerId = resolvePlayerId();
        return ResponseEntity.ok(ApiResponse.of(packService.purchasePack(playerId, PackType.BASIC)));
    }

    @Operation(summary = "Purchase advanced pack", description = "Purchases an ADVANCED pack for 175 credits. Returns the pending pack.")
    @PostMapping("/purchase/advanced")
    public ResponseEntity<ApiResponse<PendingPackDto>> purchaseAdvanced() {
        UUID playerId = resolvePlayerId();
        return ResponseEntity.ok(ApiResponse.of(packService.purchasePack(playerId, PackType.ADVANCED)));
    }

    @Operation(summary = "Free pack status", description = "Returns whether the free pack is available and, if not, how many minutes remain.")
    @GetMapping("/free/status")
    public ResponseEntity<ApiResponse<FreePackStatusResponseDto>> getFreePackStatus() {
        UUID playerId = resolvePlayerId();
        return ResponseEntity.ok(ApiResponse.of(freePackCooldownService.getStatus(playerId)));
    }

    @Operation(summary = "Pack history", description = "Returns all opened packs with the cards obtained, newest first.")
    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<PackHistoryEntryDto>>> getHistory() {
        UUID playerId = resolvePlayerId();
        return ResponseEntity.ok(ApiResponse.of(packService.getHistory(playerId)));
    }

    private UUID resolvePlayerId() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        PlayerProfileResponseDto profile = playerService.getPlayerProfile(username);
        return profile.id();
    }
}
