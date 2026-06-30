package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.entities.MissionTemplateEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerMissionEntity;
import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionStatusEnum;
import ar.edu.utn.frc.tup.piii.events.MissionActionEvent;
import ar.edu.utn.frc.tup.piii.repositories.PlayerMissionRepository;
import ar.edu.utn.frc.tup.piii.services.impl.MissionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MissionProgressUpdater")
class MissionProgressUpdaterImplTest {

    @Mock private PlayerMissionRepository playerMissionRepository;
    @Mock private MissionServiceImpl missionService;

    @InjectMocks
    private MissionProgressUpdaterImpl updater;

    private UUID playerId;
    private PlayerEntity player;
    private LocalDateTime cycleStart;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        player = PlayerEntity.builder().id(playerId).username("trainer").build();
        cycleStart = LocalDateTime.now().toLocalDate().atStartOfDay();

        when(missionService.getCurrentDailyCycleStart()).thenReturn(cycleStart);
        when(missionService.getCurrentWeeklyCycleStart()).thenReturn(cycleStart);
    }

    // ── helpers ────────────────────────────────────────────────────────────────

    private MissionTemplateEntity template(MissionActionTypeEnum actionType, int target) {
        return MissionTemplateEntity.builder()
                .id(UUID.randomUUID())
                .name("Test")
                .description("Test mission")
                .category(MissionCategoryEnum.DAILY)
                .actionType(actionType)
                .targetValue(target)
                .creditsReward(80)
                .expReward(100)
                .isActive(true)
                .build();
    }

    private PlayerMissionEntity mission(MissionActionTypeEnum actionType, int target, int progress) {
        return PlayerMissionEntity.builder()
                .id(UUID.randomUUID())
                .player(player)
                .template(template(actionType, target))
                .currentProgress(progress)
                .status(MissionStatusEnum.IN_PROGRESS)
                .cycleStart(cycleStart)
                .assignedAt(LocalDateTime.now())
                .build();
    }

    private MissionActionEvent event(MissionActionTypeEnum actionType, int delta) {
        return new MissionActionEvent(this, playerId, actionType, delta);
    }

    private MissionActionEvent eventWithParam(MissionActionTypeEnum actionType, int delta, String param) {
        return new MissionActionEvent(this, playerId, actionType, delta, param);
    }

    // ── progress increment ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("onMissionAction — progress increment")
    class ProgressIncrement {

        @Test
        @DisplayName("increments progress by the event delta")
        void incrementsProgress() {
            PlayerMissionEntity m = mission(MissionActionTypeEnum.DEAL_DAMAGE, 200, 50);

            when(playerMissionRepository.findActiveByPlayerAndActionType(
                    eq(playerId), eq(MissionActionTypeEnum.DEAL_DAMAGE),
                    eq(MissionStatusEnum.IN_PROGRESS), any()))
                    .thenReturn(List.of(m));

            updater.onMissionAction(event(MissionActionTypeEnum.DEAL_DAMAGE, 30));

            assertThat(m.getCurrentProgress()).isEqualTo(80);
            assertThat(m.getStatus()).isEqualTo(MissionStatusEnum.IN_PROGRESS);
            verify(playerMissionRepository).save(m);
        }

        @Test
        @DisplayName("caps progress at target value")
        void capsProgressAtTarget() {
            PlayerMissionEntity m = mission(MissionActionTypeEnum.DEAL_DAMAGE, 200, 190);

            when(playerMissionRepository.findActiveByPlayerAndActionType(
                    eq(playerId), eq(MissionActionTypeEnum.DEAL_DAMAGE),
                    eq(MissionStatusEnum.IN_PROGRESS), any()))
                    .thenReturn(List.of(m));

            updater.onMissionAction(event(MissionActionTypeEnum.DEAL_DAMAGE, 50));

            assertThat(m.getCurrentProgress()).isEqualTo(200);
        }

        @Test
        @DisplayName("updates multiple missions matching the same action type")
        void updatesMultipleMissions() {
            PlayerMissionEntity m1 = mission(MissionActionTypeEnum.ATTACH_ENERGY, 5, 0);
            PlayerMissionEntity m2 = mission(MissionActionTypeEnum.ATTACH_ENERGY, 25, 10);

            when(playerMissionRepository.findActiveByPlayerAndActionType(
                    eq(playerId), eq(MissionActionTypeEnum.ATTACH_ENERGY),
                    eq(MissionStatusEnum.IN_PROGRESS), any()))
                    .thenReturn(List.of(m1, m2));

            updater.onMissionAction(event(MissionActionTypeEnum.ATTACH_ENERGY, 3));

            assertThat(m1.getCurrentProgress()).isEqualTo(3);
            assertThat(m2.getCurrentProgress()).isEqualTo(13);
            verify(playerMissionRepository, times(2)).save(any());
        }

        @Test
        @DisplayName("does nothing when no missions match the action type")
        void doesNothingWhenNoMatches() {
            when(playerMissionRepository.findActiveByPlayerAndActionType(
                    any(), any(), any(), any()))
                    .thenReturn(List.of());

            updater.onMissionAction(event(MissionActionTypeEnum.WIN_GAME, 1));

            verify(playerMissionRepository, never()).save(any());
        }
    }

    // ── status transition ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("onMissionAction — status transition")
    class StatusTransition {

        @Test
        @DisplayName("transitions to COMPLETED when progress reaches target")
        void transitionsToCompleted() {
            PlayerMissionEntity m = mission(MissionActionTypeEnum.WIN_GAME, 1, 0);

            when(playerMissionRepository.findActiveByPlayerAndActionType(
                    eq(playerId), eq(MissionActionTypeEnum.WIN_GAME),
                    eq(MissionStatusEnum.IN_PROGRESS), any()))
                    .thenReturn(List.of(m));

            updater.onMissionAction(event(MissionActionTypeEnum.WIN_GAME, 1));

            assertThat(m.getCurrentProgress()).isEqualTo(1);
            assertThat(m.getStatus()).isEqualTo(MissionStatusEnum.COMPLETED);
        }

        @Test
        @DisplayName("stays IN_PROGRESS when progress does not reach target")
        void staysInProgressWhenBelowTarget() {
            PlayerMissionEntity m = mission(MissionActionTypeEnum.WIN_GAME, 5, 2);

            when(playerMissionRepository.findActiveByPlayerAndActionType(
                    eq(playerId), eq(MissionActionTypeEnum.WIN_GAME),
                    eq(MissionStatusEnum.IN_PROGRESS), any()))
                    .thenReturn(List.of(m));

            updater.onMissionAction(event(MissionActionTypeEnum.WIN_GAME, 1));

            assertThat(m.getStatus()).isEqualTo(MissionStatusEnum.IN_PROGRESS);
        }
    }

    // ── PLAY_TYPE_SPECIALIST eligibility ──────────────────────────────────────

    @Nested
    @DisplayName("onMissionAction — PLAY_TYPE_SPECIALIST eligibility")
    class TypeSpecialistEligibility {

        @Test
        @DisplayName("updates specialist mission when param matches resolved type")
        void updatesWhenParamMatches() {
            PlayerMissionEntity m = mission(MissionActionTypeEnum.PLAY_TYPE_SPECIALIST, 15, 0);
            m.setResolvedParam("FIRE");

            when(playerMissionRepository.findActiveByPlayerAndActionType(
                    eq(playerId), eq(MissionActionTypeEnum.PLAY_TYPE_SPECIALIST),
                    eq(MissionStatusEnum.IN_PROGRESS), any()))
                    .thenReturn(List.of(m));

            updater.onMissionAction(eventWithParam(MissionActionTypeEnum.PLAY_TYPE_SPECIALIST, 1, "FIRE"));

            assertThat(m.getCurrentProgress()).isEqualTo(1);
            verify(playerMissionRepository).save(m);
        }

        @Test
        @DisplayName("skips specialist mission when param does not match resolved type")
        void skipsWhenParamDoesNotMatch() {
            PlayerMissionEntity m = mission(MissionActionTypeEnum.PLAY_TYPE_SPECIALIST, 15, 0);
            m.setResolvedParam("FIRE");

            when(playerMissionRepository.findActiveByPlayerAndActionType(
                    eq(playerId), eq(MissionActionTypeEnum.PLAY_TYPE_SPECIALIST),
                    eq(MissionStatusEnum.IN_PROGRESS), any()))
                    .thenReturn(List.of(m));

            updater.onMissionAction(eventWithParam(MissionActionTypeEnum.PLAY_TYPE_SPECIALIST, 1, "WATER"));

            assertThat(m.getCurrentProgress()).isEqualTo(0);
            verify(playerMissionRepository, never()).save(any());
        }

        @Test
        @DisplayName("skips specialist mission when event param is null")
        void skipsWhenParamIsNull() {
            PlayerMissionEntity m = mission(MissionActionTypeEnum.PLAY_TYPE_SPECIALIST, 15, 0);
            m.setResolvedParam("FIRE");

            when(playerMissionRepository.findActiveByPlayerAndActionType(
                    eq(playerId), eq(MissionActionTypeEnum.PLAY_TYPE_SPECIALIST),
                    eq(MissionStatusEnum.IN_PROGRESS), any()))
                    .thenReturn(List.of(m));

            updater.onMissionAction(event(MissionActionTypeEnum.PLAY_TYPE_SPECIALIST, 1));

            assertThat(m.getCurrentProgress()).isEqualTo(0);
            verify(playerMissionRepository, never()).save(any());
        }

        @Test
        @DisplayName("always eligible for non-specialist action types regardless of param")
        void alwaysEligibleForNonSpecialistTypes() {
            PlayerMissionEntity m = mission(MissionActionTypeEnum.WIN_GAME, 5, 0);

            when(playerMissionRepository.findActiveByPlayerAndActionType(
                    eq(playerId), eq(MissionActionTypeEnum.WIN_GAME),
                    eq(MissionStatusEnum.IN_PROGRESS), any()))
                    .thenReturn(List.of(m));

            updater.onMissionAction(event(MissionActionTypeEnum.WIN_GAME, 1));

            assertThat(m.getCurrentProgress()).isEqualTo(1);
            verify(playerMissionRepository).save(m);
        }
    }
}
