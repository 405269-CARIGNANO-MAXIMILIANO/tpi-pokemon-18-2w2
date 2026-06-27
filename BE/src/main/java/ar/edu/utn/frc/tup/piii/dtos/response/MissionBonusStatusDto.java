package ar.edu.utn.frc.tup.piii.dtos.response;

import ar.edu.utn.frc.tup.piii.enums.MissionBonusStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;

public record MissionBonusStatusDto(
        MissionCategoryEnum category,
        MissionBonusStatusEnum status,
        int creditsReward,
        int expReward
) {}
