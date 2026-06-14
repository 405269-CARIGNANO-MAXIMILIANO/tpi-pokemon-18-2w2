package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.response.MissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.MissionResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProgressResponseDto;
import ar.edu.utn.frc.tup.piii.services.IMissionService;
import ar.edu.utn.frc.tup.piii.services.IPlayerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/players")
@RequiredArgsConstructor
public class PlayerController {
    private final IPlayerService playerService;
    private final IMissionService missionService;

    @GetMapping("/me")
    public ResponseEntity<PlayerProfileResponseDto> getMyProfile(
            @RequestAttribute("playerId") UUID playerId) {

        return ResponseEntity.ok(playerService.getPlayerProfile(playerId));
    }

    @GetMapping("/me/progress")
    public ResponseEntity<PlayerProgressResponseDto> getProgress(
            @RequestAttribute("playerId") UUID playerId) {

        return ResponseEntity.ok(playerService.getPlayerProgress(playerId));
    }

    @GetMapping("/me/missions")
    public ResponseEntity<List<MissionResponseDto>> getMissions(
            @RequestAttribute("playerId") UUID playerId) {

        return ResponseEntity.ok(missionService.getPlayerMissions(playerId));
    }

    @PostMapping("/me/missions/{id}/claim")
    public ResponseEntity<MissionClaimResponseDto> claimMission(
            @PathVariable UUID id,
            @RequestAttribute("playerId") UUID playerId) {

        return ResponseEntity.ok(missionService.claimMissionReward(id, playerId));
    }
}
