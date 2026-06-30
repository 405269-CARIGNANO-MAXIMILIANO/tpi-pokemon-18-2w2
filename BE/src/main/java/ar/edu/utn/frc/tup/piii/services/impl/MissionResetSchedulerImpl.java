package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.services.MissionResetScheduler;
import ar.edu.utn.frc.tup.piii.services.MissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MissionResetSchedulerImpl implements MissionResetScheduler {

    private final MissionService missionService;

    @Override
    @Scheduled(cron = "0 0 0 * * *")
    public void resetDaily() {
        missionService.resetDailyMissions();
    }

    @Override
    @Scheduled(cron = "0 0 0 * * MON")
    public void resetWeekly() {
        missionService.resetWeeklyMissions();
    }
}
