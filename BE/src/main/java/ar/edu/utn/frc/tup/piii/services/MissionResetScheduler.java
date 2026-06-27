package ar.edu.utn.frc.tup.piii.services;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MissionResetScheduler {

    private final MissionService missionService;

    @Scheduled(cron = "0 0 0 * * *")
    public void resetDaily() {
        missionService.resetDailyMissions();
    }

    @Scheduled(cron = "0 0 0 * * MON")
    public void resetWeekly() {
        missionService.resetWeeklyMissions();
    }
}
