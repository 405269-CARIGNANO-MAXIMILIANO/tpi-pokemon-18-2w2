package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.MissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.MissionResponseDto;
import ar.edu.utn.frc.tup.piii.entities.MissionsEntity;
import ar.edu.utn.frc.tup.piii.repositories.MissionsRepository;
import ar.edu.utn.frc.tup.piii.services.ILevelService;
import ar.edu.utn.frc.tup.piii.services.IMissionService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MissionServiceImpl implements IMissionService {

    private final MissionsRepository missionRepository;
    private final ILevelService levelService;

    @Override
    public List<MissionResponseDto> getPlayerMissions(UUID playerId) {
        return missionRepository.findByPlayerId(playerId)
                .stream()
                .map(mission -> new MissionResponseDto(
                        mission.getId(),
                        mission.getMissionType(),
                        mission.getDescription(),
                        mission.getTargetValue(),
                        mission.getCurrentValue(),
                        mission.isCompleted(),
                        mission.getXpReward(),
                        mission.getCompletedAt()
                ))
                .toList();
    }

    @Override
    @Transactional
    public MissionClaimResponseDto claimMissionReward(UUID missionId, UUID playerId) {
        MissionsEntity mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Mission not found with id=" + missionId
                ));

        if (!mission.getPlayer().getId().equals(playerId)) {
            throw new IllegalArgumentException(
                    "Mission with id=" + missionId +
                            " does not belong to player with id=" + playerId
            );
        }

        if (mission.isCompleted()) {
            throw new IllegalStateException(
                    "Mission with id=" + missionId + " has already been claimed"
            );
        }

        if (mission.getCurrentValue() < mission.getTargetValue()) {
            throw new IllegalStateException(
                    "Mission with id=" + missionId + " is not completed yet. Progress: " +
                            mission.getCurrentValue() + "/" + mission.getTargetValue()
            );
        }

        mission.setCompleted(true);
        mission.setCompletedAt(LocalDateTime.now());
        missionRepository.save(mission);

        boolean leveledUp = levelService.addExperience(playerId, mission.getXpReward());

        return new MissionClaimResponseDto(
                mission.getId(),
                mission.getXpReward(),
                leveledUp
        );
    }
}
