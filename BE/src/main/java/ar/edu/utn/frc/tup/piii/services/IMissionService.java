package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.MissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.MissionResponseDto;

import java.util.List;
import java.util.UUID;

public interface IMissionService {
    List<MissionResponseDto> getPlayerMissions(UUID playerId);
    MissionClaimResponseDto claimMissionReward(UUID missionId, UUID playerId);
}
