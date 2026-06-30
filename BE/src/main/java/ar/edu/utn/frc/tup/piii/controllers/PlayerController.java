package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdatePlayerRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.MissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.MissionResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerCollectionCardDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProgressResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerSummaryDto;
import ar.edu.utn.frc.tup.piii.services.MissionService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/players")
@RequiredArgsConstructor
@Tag(name = "Players", description = "Player profile and mission management")
public class PlayerController {

    private final PlayerService playerService;
    private final MissionService missionService;
    private final GameEngineService gameEngineService;

    @Operation(summary = "Get player id and username by id")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PlayerSummaryDto>> getPlayerById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.of(playerService.getPlayerById(id)));
    }

    @Operation(summary = "Get authenticated player profile")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<PlayerProfileResponseDto>> getMyProfile() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(ApiResponse.of(playerService.getPlayerProfile(username)));
    }

    @Operation(summary = "Get the authenticated player's card collection")
    @GetMapping("/me/cards")
    public ResponseEntity<ApiResponse<List<PlayerCollectionCardDto>>> getMyCards() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        PlayerProfileResponseDto profile = playerService.getPlayerProfile(username);
        return ResponseEntity.ok(ApiResponse.of(playerService.getPlayerCollection(profile.id())));
    }

    @Operation(summary = "Get authenticated player progress")
    @GetMapping("/me/progress")
    public ResponseEntity<ApiResponse<PlayerProgressResponseDto>> getProgress() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        PlayerProfileResponseDto profile = playerService.getPlayerProfile(username);
        return ResponseEntity.ok(ApiResponse.of(playerService.getPlayerProgress(profile.id())));
    }

    @Operation(summary = "Get missions for the authenticated player")
    @GetMapping("/me/missions")
    public ResponseEntity<ApiResponse<List<MissionResponseDto>>> getMissions() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        PlayerProfileResponseDto profile = playerService.getPlayerProfile(username);
        return ResponseEntity.ok(ApiResponse.of(missionService.getPlayerMissions(profile.id())));
    }

    @Operation(summary = "Update authenticated player profile")
    @PutMapping("/me")
    public ResponseEntity<ApiResponse<AuthResponseDto>> updateMyProfile(
            @Valid @RequestBody UpdatePlayerRequestDto dto) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(ApiResponse.of(playerService.updateProfile(username, dto)));
    }

    @Operation(summary = "Delete authenticated player account")
    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteMyAccount() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        playerService.deleteAccount(username);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Get the authenticated player's active game id, if any")
    @GetMapping("/me/active-game")
    public ResponseEntity<ApiResponse<Map<String, String>>> getActiveGame() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        PlayerProfileResponseDto profile = playerService.getPlayerProfile(username);
        return gameEngineService.findLiveActiveGameId(profile.id())
                .map(id -> ResponseEntity.ok(ApiResponse.of(Map.of("gameId", id.toString()))))
                .orElseGet(() -> ResponseEntity.noContent().<ApiResponse<Map<String, String>>>build());
    }

    @Operation(summary = "Claim a mission reward")
    @PostMapping("/me/missions/{id}/claim")
    public ResponseEntity<ApiResponse<MissionClaimResponseDto>> claimMission(@PathVariable UUID id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        PlayerProfileResponseDto profile = playerService.getPlayerProfile(username);
        return ResponseEntity.ok(ApiResponse.of(missionService.claimMissionReward(id, profile.id())));
    }
}
