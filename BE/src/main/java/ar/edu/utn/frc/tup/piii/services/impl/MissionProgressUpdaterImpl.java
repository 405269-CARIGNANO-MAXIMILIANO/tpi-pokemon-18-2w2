package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.entities.PlayerMissionEntity;
import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionStatusEnum;
import ar.edu.utn.frc.tup.piii.events.MissionActionEvent;
import ar.edu.utn.frc.tup.piii.repositories.PlayerMissionRepository;
import ar.edu.utn.frc.tup.piii.services.MissionProgressUpdater;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class MissionProgressUpdaterImpl implements MissionProgressUpdater {

    private final PlayerMissionRepository playerMissionRepository;
    private final MissionServiceImpl missionService;

    @Override
    @EventListener
    @Transactional
    public void onMissionAction(MissionActionEvent event) {
        LocalDateTime dailyCycleStart = missionService.getCurrentDailyCycleStart();
        LocalDateTime weeklyCycleStart = missionService.getCurrentWeeklyCycleStart();

        List<PlayerMissionEntity> candidates = playerMissionRepository.findActiveByPlayerAndActionType(
                event.getPlayerId(),
                event.getActionType(),
                MissionStatusEnum.IN_PROGRESS,
                List.of(dailyCycleStart, weeklyCycleStart));

        for (PlayerMissionEntity mission : candidates) {
            if (!isEligible(mission, event)) {
                continue;
            }

            int target = mission.getTemplate().getTargetValue();
            int updated = Math.min(mission.getCurrentProgress() + event.getDelta(), target);
            mission.setCurrentProgress(updated);

            if (updated >= target) {
                mission.setStatus(MissionStatusEnum.COMPLETED);
            }

            playerMissionRepository.save(mission);
        }
    }

    private boolean isEligible(PlayerMissionEntity mission, MissionActionEvent event) {
        if (mission.getTemplate().getActionType() != MissionActionTypeEnum.PLAY_TYPE_SPECIALIST) {
            return true;
        }
        String resolved = mission.getResolvedParam();
        return resolved != null && resolved.equalsIgnoreCase(event.getParam());
    }
}
