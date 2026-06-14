package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.MissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.MissionResponseDto;

import java.util.List;
import java.util.UUID;

/**
 * Contract for player mission management and reward claiming.
 */
public interface MissionService {

    List<MissionResponseDto> getPlayerMissions(UUID playerId);

    MissionClaimResponseDto claimMissionReward(UUID missionId, UUID playerId);
}
