package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.List;

public record PlayerMissionsOverviewDto(
        List<PlayerMissionResponseDto> daily,
        List<PlayerMissionResponseDto> weekly,
        MissionBonusStatusDto dailyBonus,
        MissionBonusStatusDto weeklyBonus
) {}
