package ar.edu.utn.frc.tup.piii.services.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import ar.edu.utn.frc.tup.piii.services.MissionService;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("MissionResetScheduler")
class MissionResetSchedulerImplTest {

    @Mock private MissionService missionService;

    @InjectMocks
    private MissionResetSchedulerImpl scheduler;

    @Nested
    @DisplayName("resetDaily")
    class ResetDaily {

        @Test
        @DisplayName("delegates to missionService.resetDailyMissions")
        void delegatesToService() {
            scheduler.resetDaily();

            verify(missionService).resetDailyMissions();
        }
    }

    @Nested
    @DisplayName("resetWeekly")
    class ResetWeekly {

        @Test
        @DisplayName("delegates to missionService.resetWeeklyMissions")
        void delegatesToService() {
            scheduler.resetWeekly();

            verify(missionService).resetWeeklyMissions();
        }
    }
}
