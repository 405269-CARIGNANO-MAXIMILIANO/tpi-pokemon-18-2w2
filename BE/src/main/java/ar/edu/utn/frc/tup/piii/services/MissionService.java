package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.MissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.MissionResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerMissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerMissionsOverviewDto;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;

import java.util.List;
import java.util.UUID;

public interface MissionService {

    List<MissionResponseDto> getPlayerMissions(UUID playerId);

    MissionClaimResponseDto claimMissionReward(UUID missionId, UUID playerId);

    PlayerMissionsOverviewDto getPlayerMissionsOverview(UUID playerId);

    PlayerMissionClaimResponseDto claimPlayerMission(UUID missionId, UUID playerId);

    PlayerMissionClaimResponseDto claimBonus(UUID playerId, MissionCategoryEnum category);

    void resetDailyMissions();

    void resetWeeklyMissions();
}
