package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerMissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerMissionsOverviewDto;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;
import ar.edu.utn.frc.tup.piii.services.MissionService;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/missions")
@RequiredArgsConstructor
@Tag(name = "Missions", description = "Daily and weekly mission management")
public class MissionController {

    private final MissionService missionService;
    private final PlayerService playerService;

    @Operation(summary = "Get active daily and weekly missions for the authenticated player")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<PlayerMissionsOverviewDto>> getMyMissions() {
        UUID playerId = getAuthenticatedPlayerId();
        return ResponseEntity.ok(ApiResponse.of(missionService.getPlayerMissionsOverview(playerId)));
    }

    @Operation(summary = "Claim the reward of a completed mission")
    @PostMapping("/{id}/claim")
    public ResponseEntity<ApiResponse<PlayerMissionClaimResponseDto>> claimMission(
            @PathVariable UUID id) {
        UUID playerId = getAuthenticatedPlayerId();
        return ResponseEntity.ok(ApiResponse.of(missionService.claimPlayerMission(id, playerId)));
    }

    @Operation(summary = "Claim the streak bonus after completing all 5 missions of a cycle")
    @PostMapping("/bonus/{category}/claim")
    public ResponseEntity<ApiResponse<PlayerMissionClaimResponseDto>> claimBonus(
            @PathVariable MissionCategoryEnum category) {
        UUID playerId = getAuthenticatedPlayerId();
        return ResponseEntity.ok(ApiResponse.of(missionService.claimBonus(playerId, category)));
    }

    private UUID getAuthenticatedPlayerId() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return playerService.getPlayerProfile(username).id();
    }
}
