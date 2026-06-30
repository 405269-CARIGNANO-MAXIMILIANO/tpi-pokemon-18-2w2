package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.MissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.MissionResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerMissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerMissionsOverviewDto;
import ar.edu.utn.frc.tup.piii.entities.MissionsEntity;
import ar.edu.utn.frc.tup.piii.enums.MissionType;
import ar.edu.utn.frc.tup.piii.entities.MissionTemplateEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerMissionBonusEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerMissionEntity;
import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionBonusStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionStatusEnum;
import ar.edu.utn.frc.tup.piii.repositories.MissionTemplateRepository;
import ar.edu.utn.frc.tup.piii.repositories.MissionsRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerMissionBonusRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerMissionRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.LevelService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MissionServiceImpl")
class MissionServiceImplTest {

    @Mock private MissionsRepository missionRepository;
    @Mock private MissionTemplateRepository templateRepository;
    @Mock private PlayerMissionRepository playerMissionRepository;
    @Mock private PlayerMissionBonusRepository bonusRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private LevelService levelService;
    @Mock private PlayerService playerService;

    @InjectMocks
    private MissionServiceImpl missionService;

    private UUID playerId;
    private PlayerEntity player;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        player = PlayerEntity.builder().id(playerId).username("trainer").build();
    }

    // ── helpers ────────────────────────────────────────────────────────────────

    private MissionTemplateEntity template(MissionCategoryEnum category, MissionActionTypeEnum actionType) {
        return MissionTemplateEntity.builder()
                .id(UUID.randomUUID())
                .name("Test Mission")
                .description("Do something")
                .category(category)
                .actionType(actionType)
                .targetValue(3)
                .creditsReward(80)
                .expReward(100)
                .isActive(true)
                .build();
    }

    private PlayerMissionEntity playerMission(MissionTemplateEntity tmpl, MissionStatusEnum status, int progress) {
        return PlayerMissionEntity.builder()
                .id(UUID.randomUUID())
                .player(player)
                .template(tmpl)
                .currentProgress(progress)
                .status(status)
                .cycleStart(missionService.getCurrentDailyCycleStart())
                .assignedAt(LocalDateTime.now())
                .build();
    }

    private List<MissionTemplateEntity> poolOf(int size, MissionCategoryEnum category) {
        return java.util.stream.IntStream.range(0, size)
                .mapToObj(i -> template(category, MissionActionTypeEnum.PLAY_GAME))
                .toList();
    }

    // ── getPlayerMissionsOverview ──────────────────────────────────────────────

    @Nested
    @DisplayName("getPlayerMissionsOverview")
    class GetPlayerMissionsOverview {

        @Test
        @DisplayName("returns existing missions when cycle already has assignments")
        void returnsExistingMissions() {
            when(playerRepository.findById(playerId)).thenReturn(Optional.of(player));

            // Need exactly MISSIONS_PER_CYCLE (5) so the service doesn't enter the "fill gap" branch
            List<PlayerMissionEntity> dailyMissions = java.util.stream.IntStream.range(0, 5)
                    .mapToObj(i -> playerMission(template(MissionCategoryEnum.DAILY, MissionActionTypeEnum.PLAY_GAME), MissionStatusEnum.IN_PROGRESS, 0))
                    .toList();
            List<PlayerMissionEntity> weeklyMissions = java.util.stream.IntStream.range(0, 5)
                    .mapToObj(i -> playerMission(template(MissionCategoryEnum.WEEKLY, MissionActionTypeEnum.WIN_GAME), MissionStatusEnum.IN_PROGRESS, 0))
                    .toList();

            when(playerMissionRepository.findByCategoryAndCycle(eq(playerId), eq(MissionCategoryEnum.DAILY), any()))
                    .thenReturn(dailyMissions);
            when(playerMissionRepository.findByCategoryAndCycle(eq(playerId), eq(MissionCategoryEnum.WEEKLY), any()))
                    .thenReturn(weeklyMissions);
            when(bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(eq(playerId), any(), any()))
                    .thenReturn(Optional.empty());

            PlayerMissionsOverviewDto result = missionService.getPlayerMissionsOverview(playerId);

            assertThat(result.daily()).hasSize(5);
            assertThat(result.weekly()).hasSize(5);
            verify(templateRepository, never()).findByCategoryAndIsActiveTrue(any());
        }

        @Test
        @DisplayName("assigns 5 new missions when no cycle exists yet")
        void assignsMissionsWhenNoneExist() {
            when(playerRepository.findById(playerId)).thenReturn(Optional.of(player));
            when(playerMissionRepository.findByCategoryAndCycle(any(), any(), any()))
                    .thenReturn(List.of());
            when(templateRepository.findByCategoryAndIsActiveTrue(MissionCategoryEnum.DAILY))
                    .thenReturn(poolOf(15, MissionCategoryEnum.DAILY));
            when(templateRepository.findByCategoryAndIsActiveTrue(MissionCategoryEnum.WEEKLY))
                    .thenReturn(poolOf(15, MissionCategoryEnum.WEEKLY));
            when(playerMissionRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
            when(bonusRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(any(), any(), any()))
                    .thenReturn(Optional.empty());

            PlayerMissionsOverviewDto result = missionService.getPlayerMissionsOverview(playerId);

            assertThat(result.daily()).hasSize(5);
            assertThat(result.weekly()).hasSize(5);
        }

        @Test
        @DisplayName("throws UsernameNotFoundException when player does not exist")
        void throwsWhenPlayerNotFound() {
            when(playerRepository.findById(playerId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> missionService.getPlayerMissionsOverview(playerId))
                    .isInstanceOf(org.springframework.security.core.userdetails.UsernameNotFoundException.class);
        }
    }

    // ── claimPlayerMission ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("claimPlayerMission")
    class ClaimPlayerMission {

        @Test
        @DisplayName("claims a COMPLETED mission and awards credits and exp")
        void claimsCompletedMission() {
            MissionTemplateEntity tmpl = template(MissionCategoryEnum.DAILY, MissionActionTypeEnum.WIN_GAME);
            PlayerMissionEntity mission = playerMission(tmpl, MissionStatusEnum.COMPLETED, 3);
            UUID missionId = mission.getId();

            when(playerMissionRepository.findById(missionId)).thenReturn(Optional.of(mission));
            when(levelService.addExperience(playerId, 100)).thenReturn(false);
            when(playerMissionRepository.countByPlayerCategoryAndStatus(
                    eq(playerId), eq(MissionCategoryEnum.DAILY), any(), eq(MissionStatusEnum.CLAIMED)))
                    .thenReturn(4L);

            PlayerMissionClaimResponseDto result = missionService.claimPlayerMission(missionId, playerId);

            assertThat(result.creditsAwarded()).isEqualTo(80);
            assertThat(result.expAwarded()).isEqualTo(100);
            assertThat(result.bonusUnlocked()).isFalse();
            assertThat(mission.getStatus()).isEqualTo(MissionStatusEnum.CLAIMED);
            verify(playerService).addCredits(playerId, 80);
            verify(levelService).addExperience(playerId, 100);
        }

        @Test
        @DisplayName("unlocks bonus when all 5 missions are claimed")
        void unlocksBonusWhenAllMissionsClaimed() {
            MissionTemplateEntity tmpl = template(MissionCategoryEnum.DAILY, MissionActionTypeEnum.WIN_GAME);
            PlayerMissionEntity mission = playerMission(tmpl, MissionStatusEnum.COMPLETED, 3);
            UUID missionId = mission.getId();

            PlayerMissionBonusEntity bonus = PlayerMissionBonusEntity.builder()
                    .id(UUID.randomUUID())
                    .player(player)
                    .category(MissionCategoryEnum.DAILY)
                    .cycleStart(missionService.getCurrentDailyCycleStart())
                    .status(MissionBonusStatusEnum.LOCKED)
                    .build();

            when(playerMissionRepository.findById(missionId)).thenReturn(Optional.of(mission));
            when(levelService.addExperience(any(), anyInt())).thenReturn(false);
            when(playerMissionRepository.countByPlayerCategoryAndStatus(
                    eq(playerId), eq(MissionCategoryEnum.DAILY), any(), eq(MissionStatusEnum.CLAIMED)))
                    .thenReturn(5L);
            when(bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(
                    eq(playerId), eq(MissionCategoryEnum.DAILY), any()))
                    .thenReturn(Optional.of(bonus));

            PlayerMissionClaimResponseDto result = missionService.claimPlayerMission(missionId, playerId);

            assertThat(result.bonusUnlocked()).isTrue();
            assertThat(bonus.getStatus()).isEqualTo(MissionBonusStatusEnum.UNLOCKED);
            verify(bonusRepository).save(bonus);
        }

        @Test
        @DisplayName("throws NOT_FOUND when mission does not exist")
        void throwsWhenMissionNotFound() {
            UUID missionId = UUID.randomUUID();
            when(playerMissionRepository.findById(missionId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> missionService.claimPlayerMission(missionId, playerId))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("404");
        }

        @Test
        @DisplayName("throws FORBIDDEN when mission belongs to another player")
        void throwsWhenMissionBelongsToAnotherPlayer() {
            MissionTemplateEntity tmpl = template(MissionCategoryEnum.DAILY, MissionActionTypeEnum.WIN_GAME);
            PlayerEntity other = PlayerEntity.builder().id(UUID.randomUUID()).build();
            PlayerMissionEntity mission = PlayerMissionEntity.builder()
                    .id(UUID.randomUUID())
                    .player(other)
                    .template(tmpl)
                    .status(MissionStatusEnum.COMPLETED)
                    .cycleStart(LocalDateTime.now())
                    .build();

            when(playerMissionRepository.findById(mission.getId())).thenReturn(Optional.of(mission));

            assertThatThrownBy(() -> missionService.claimPlayerMission(mission.getId(), playerId))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("403");
        }

        @Test
        @DisplayName("throws CONFLICT when mission is already CLAIMED")
        void throwsWhenAlreadyClaimed() {
            MissionTemplateEntity tmpl = template(MissionCategoryEnum.DAILY, MissionActionTypeEnum.WIN_GAME);
            PlayerMissionEntity mission = playerMission(tmpl, MissionStatusEnum.CLAIMED, 3);

            when(playerMissionRepository.findById(mission.getId())).thenReturn(Optional.of(mission));

            assertThatThrownBy(() -> missionService.claimPlayerMission(mission.getId(), playerId))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("409");
        }

        @Test
        @DisplayName("throws UNPROCESSABLE_ENTITY when mission is still IN_PROGRESS")
        void throwsWhenStillInProgress() {
            MissionTemplateEntity tmpl = template(MissionCategoryEnum.DAILY, MissionActionTypeEnum.WIN_GAME);
            PlayerMissionEntity mission = playerMission(tmpl, MissionStatusEnum.IN_PROGRESS, 1);

            when(playerMissionRepository.findById(mission.getId())).thenReturn(Optional.of(mission));

            assertThatThrownBy(() -> missionService.claimPlayerMission(mission.getId(), playerId))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("422");
        }
    }

    // ── claimBonus ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("claimBonus")
    class ClaimBonus {

        @Test
        @DisplayName("claims UNLOCKED daily bonus and awards 80 credits and 100 exp")
        void claimsDailyBonus() {
            PlayerMissionBonusEntity bonus = PlayerMissionBonusEntity.builder()
                    .id(UUID.randomUUID())
                    .player(player)
                    .category(MissionCategoryEnum.DAILY)
                    .cycleStart(missionService.getCurrentDailyCycleStart())
                    .status(MissionBonusStatusEnum.UNLOCKED)
                    .build();

            when(bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(
                    eq(playerId), eq(MissionCategoryEnum.DAILY), any()))
                    .thenReturn(Optional.of(bonus));
            when(levelService.addExperience(playerId, 100)).thenReturn(false);

            PlayerMissionClaimResponseDto result = missionService.claimBonus(playerId, MissionCategoryEnum.DAILY);

            assertThat(result.creditsAwarded()).isEqualTo(80);
            assertThat(result.expAwarded()).isEqualTo(100);
            assertThat(bonus.getStatus()).isEqualTo(MissionBonusStatusEnum.CLAIMED);
            verify(playerService).addCredits(playerId, 80);
        }

        @Test
        @DisplayName("claims UNLOCKED weekly bonus and awards 200 credits and 250 exp")
        void claimsWeeklyBonus() {
            PlayerMissionBonusEntity bonus = PlayerMissionBonusEntity.builder()
                    .id(UUID.randomUUID())
                    .player(player)
                    .category(MissionCategoryEnum.WEEKLY)
                    .cycleStart(missionService.getCurrentWeeklyCycleStart())
                    .status(MissionBonusStatusEnum.UNLOCKED)
                    .build();

            when(bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(
                    eq(playerId), eq(MissionCategoryEnum.WEEKLY), any()))
                    .thenReturn(Optional.of(bonus));
            when(levelService.addExperience(playerId, 250)).thenReturn(true);

            PlayerMissionClaimResponseDto result = missionService.claimBonus(playerId, MissionCategoryEnum.WEEKLY);

            assertThat(result.creditsAwarded()).isEqualTo(200);
            assertThat(result.expAwarded()).isEqualTo(250);
            assertThat(result.leveledUp()).isTrue();
        }

        @Test
        @DisplayName("throws UNPROCESSABLE_ENTITY when bonus is still LOCKED")
        void throwsWhenBonusLocked() {
            PlayerMissionBonusEntity bonus = PlayerMissionBonusEntity.builder()
                    .id(UUID.randomUUID()).player(player)
                    .category(MissionCategoryEnum.DAILY)
                    .cycleStart(missionService.getCurrentDailyCycleStart())
                    .status(MissionBonusStatusEnum.LOCKED).build();

            when(bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(
                    eq(playerId), eq(MissionCategoryEnum.DAILY), any()))
                    .thenReturn(Optional.of(bonus));

            assertThatThrownBy(() -> missionService.claimBonus(playerId, MissionCategoryEnum.DAILY))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("422");
        }

        @Test
        @DisplayName("throws CONFLICT when bonus is already CLAIMED")
        void throwsWhenBonusAlreadyClaimed() {
            PlayerMissionBonusEntity bonus = PlayerMissionBonusEntity.builder()
                    .id(UUID.randomUUID()).player(player)
                    .category(MissionCategoryEnum.DAILY)
                    .cycleStart(missionService.getCurrentDailyCycleStart())
                    .status(MissionBonusStatusEnum.CLAIMED).build();

            when(bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(
                    eq(playerId), eq(MissionCategoryEnum.DAILY), any()))
                    .thenReturn(Optional.of(bonus));

            assertThatThrownBy(() -> missionService.claimBonus(playerId, MissionCategoryEnum.DAILY))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("409");
        }

        @Test
        @DisplayName("throws NOT_FOUND when no bonus record exists for the cycle")
        void throwsWhenBonusNotFound() {
            when(bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(any(), any(), any()))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> missionService.claimBonus(playerId, MissionCategoryEnum.DAILY))
                    .isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("404");
        }
    }

    // ── resetDailyMissions ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("resetDailyMissions")
    class ResetDailyMissions {

        @Test
        @DisplayName("deletes IN_PROGRESS and COMPLETED daily missions from previous cycle")
        void deletesExpiredDailyMissions() {
            missionService.resetDailyMissions();

            ArgumentCaptor<List<MissionStatusEnum>> statusCaptor = ArgumentCaptor.forClass(List.class);
            verify(playerMissionRepository).deleteExpiredMissions(statusCaptor.capture(), any());
            assertThat(statusCaptor.getValue())
                    .containsExactlyInAnyOrder(MissionStatusEnum.IN_PROGRESS, MissionStatusEnum.COMPLETED);
        }

        @Test
        @DisplayName("deletes LOCKED and UNLOCKED bonus records from previous cycle")
        void deletesExpiredBonusRecords() {
            missionService.resetDailyMissions();

            ArgumentCaptor<List<MissionBonusStatusEnum>> bonusCaptor = ArgumentCaptor.forClass(List.class);
            verify(bonusRepository).deleteExpiredBonuses(bonusCaptor.capture(), any());
            assertThat(bonusCaptor.getValue())
                    .containsExactlyInAnyOrder(MissionBonusStatusEnum.LOCKED, MissionBonusStatusEnum.UNLOCKED);
        }
    }

    // ── resetWeeklyMissions ────────────────────────────────────────────────────

    @Nested
    @DisplayName("resetWeeklyMissions")
    class ResetWeeklyMissions {

        @Test
        @DisplayName("deletes IN_PROGRESS and COMPLETED weekly missions from previous cycle")
        void deletesExpiredWeeklyMissions() {
            missionService.resetWeeklyMissions();

            verify(playerMissionRepository).deleteExpiredMissions(
                    eq(List.of(MissionStatusEnum.IN_PROGRESS, MissionStatusEnum.COMPLETED)), any());
        }

        @Test
        @DisplayName("deletes LOCKED and UNLOCKED weekly bonus records from previous cycle")
        void deletesExpiredWeeklyBonusRecords() {
            missionService.resetWeeklyMissions();

            verify(bonusRepository).deleteExpiredBonuses(
                    eq(List.of(MissionBonusStatusEnum.LOCKED, MissionBonusStatusEnum.UNLOCKED)), any());
        }
    }

    // ── assignMissions ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("assignMissions (via getPlayerMissionsOverview)")
    class AssignMissions {

        @Test
        @DisplayName("creates a LOCKED bonus record when assigning new missions")
        void createsLockedBonusOnAssignment() {
            when(playerRepository.findById(playerId)).thenReturn(Optional.of(player));
            when(playerMissionRepository.findByCategoryAndCycle(any(), any(), any())).thenReturn(List.of());
            when(templateRepository.findByCategoryAndIsActiveTrue(any())).thenReturn(poolOf(15, MissionCategoryEnum.DAILY));
            when(playerMissionRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
            when(bonusRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(any(), any(), any()))
                    .thenReturn(Optional.empty());

            missionService.getPlayerMissionsOverview(playerId);

            ArgumentCaptor<PlayerMissionBonusEntity> bonusCaptor =
                    ArgumentCaptor.forClass(PlayerMissionBonusEntity.class);
            verify(bonusRepository, times(2)).save(bonusCaptor.capture());
            bonusCaptor.getAllValues()
                    .forEach(b -> assertThat(b.getStatus()).isEqualTo(MissionBonusStatusEnum.LOCKED));
        }

        @Test
        @DisplayName("resolves a random energy type for PLAY_TYPE_SPECIALIST missions")
        void resolvesEnergyTypeForSpecialistMission() {
            when(playerRepository.findById(playerId)).thenReturn(Optional.of(player));
            when(playerMissionRepository.findByCategoryAndCycle(any(), any(), any())).thenReturn(List.of());

            MissionTemplateEntity specialist = template(MissionCategoryEnum.WEEKLY, MissionActionTypeEnum.PLAY_TYPE_SPECIALIST);
            when(templateRepository.findByCategoryAndIsActiveTrue(any()))
                    .thenReturn(List.of(specialist, specialist, specialist, specialist, specialist));
            when(playerMissionRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
            when(bonusRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(any(), any(), any()))
                    .thenReturn(Optional.empty());

            missionService.getPlayerMissionsOverview(playerId);

            ArgumentCaptor<List<PlayerMissionEntity>> captor = ArgumentCaptor.forClass(List.class);
            verify(playerMissionRepository, times(2)).saveAll(captor.capture());
            captor.getAllValues().stream()
                    .flatMap(List::stream)
                    .filter(pm -> pm.getTemplate().getActionType() == MissionActionTypeEnum.PLAY_TYPE_SPECIALIST)
                    .forEach(pm -> assertThat(pm.getResolvedParam()).isNotNull());
        }
    }

    // ── getPlayerMissions ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("getPlayerMissions")
    class GetPlayerMissions {

        @Test
        @DisplayName("returns mapped mission DTOs for the player")
        void returnsMappedMissions() {
            UUID missionId = UUID.randomUUID();
            MissionsEntity mission = MissionsEntity.builder()
                    .id(missionId)
                    .player(player)
                    .missionType(MissionType.WIN_BATTLE)
                    .description("Win 3 games")
                    .targetValue(3)
                    .currentValue(1)
                    .completed(false)
                    .xpReward(100)
                    .build();

            when(missionRepository.findByPlayerId(playerId)).thenReturn(List.of(mission));

            List<MissionResponseDto> result = missionService.getPlayerMissions(playerId);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).id()).isEqualTo(missionId);
            assertThat(result.get(0).targetValue()).isEqualTo(3);
            assertThat(result.get(0).currentValue()).isEqualTo(1);
            assertThat(result.get(0).xpReward()).isEqualTo(100);
        }

        @Test
        @DisplayName("returns empty list when player has no missions")
        void returnsEmptyWhenNoMissions() {
            when(missionRepository.findByPlayerId(playerId)).thenReturn(List.of());

            List<MissionResponseDto> result = missionService.getPlayerMissions(playerId);

            assertThat(result).isEmpty();
        }
    }

    // ── claimMissionReward ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("claimMissionReward")
    class ClaimMissionReward {

        private MissionsEntity buildMission(boolean completed, int current, int target) {
            return MissionsEntity.builder()
                    .id(UUID.randomUUID())
                    .player(player)
                    .missionType(MissionType.WIN_BATTLE)
                    .description("desc")
                    .targetValue(target)
                    .currentValue(current)
                    .completed(completed)
                    .xpReward(50)
                    .build();
        }

        @Test
        @DisplayName("claims completed mission and returns xp reward")
        void claimsCompletedMission() {
            MissionsEntity mission = buildMission(false, 3, 3);
            UUID missionId = mission.getId();

            when(missionRepository.findById(missionId)).thenReturn(Optional.of(mission));
            when(levelService.addExperience(playerId, 50)).thenReturn(false);
            when(missionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            MissionClaimResponseDto result = missionService.claimMissionReward(missionId, playerId);

            assertThat(result.xpEarned()).isEqualTo(50);
            assertThat(result.leveledUp()).isFalse();
            assertThat(mission.isCompleted()).isTrue();
            assertThat(mission.getCompletedAt()).isNotNull();
            verify(missionRepository).save(mission);
        }

        @Test
        @DisplayName("throws when mission not found")
        void throwsWhenMissionNotFound() {
            UUID missionId = UUID.randomUUID();
            when(missionRepository.findById(missionId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> missionService.claimMissionReward(missionId, playerId))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Mission not found");
        }

        @Test
        @DisplayName("throws when mission belongs to another player")
        void throwsWhenMissionBelongsToAnotherPlayer() {
            PlayerEntity other = PlayerEntity.builder().id(UUID.randomUUID()).build();
            MissionsEntity mission = MissionsEntity.builder()
                    .id(UUID.randomUUID())
                    .player(other)
                    .missionType(MissionType.WIN_BATTLE)
                    .description("desc")
                    .targetValue(3)
                    .currentValue(3)
                    .completed(false)
                    .xpReward(50)
                    .build();

            when(missionRepository.findById(mission.getId())).thenReturn(Optional.of(mission));

            assertThatThrownBy(() -> missionService.claimMissionReward(mission.getId(), playerId))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("does not belong");
        }

        @Test
        @DisplayName("throws when mission is already claimed")
        void throwsWhenAlreadyClaimed() {
            MissionsEntity mission = buildMission(true, 3, 3);
            when(missionRepository.findById(mission.getId())).thenReturn(Optional.of(mission));

            assertThatThrownBy(() -> missionService.claimMissionReward(mission.getId(), playerId))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("already been claimed");
        }

        @Test
        @DisplayName("throws when mission is not completed yet")
        void throwsWhenNotCompletedYet() {
            MissionsEntity mission = buildMission(false, 1, 3);
            when(missionRepository.findById(mission.getId())).thenReturn(Optional.of(mission));

            assertThatThrownBy(() -> missionService.claimMissionReward(mission.getId(), playerId))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("not completed yet");
        }

        @Test
        @DisplayName("leveledUp=true when level service returns true")
        void returnsLevelUpTrueWhenLeveled() {
            MissionsEntity mission = buildMission(false, 3, 3);
            UUID missionId = mission.getId();

            when(missionRepository.findById(missionId)).thenReturn(Optional.of(mission));
            when(levelService.addExperience(playerId, 50)).thenReturn(true);
            when(missionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            MissionClaimResponseDto result = missionService.claimMissionReward(missionId, playerId);

            assertThat(result.leveledUp()).isTrue();
        }
    }

    // ── checkAndUnlockBonus — bonus already UNLOCKED ──────────────────────────

    @Nested
    @DisplayName("checkAndUnlockBonus edge cases")
    class CheckAndUnlockBonusEdgeCases {

        @Test
        @DisplayName("does not save bonus when it is already UNLOCKED")
        void doesNotSaveBonusWhenAlreadyUnlocked() {
            MissionTemplateEntity tmpl = template(MissionCategoryEnum.DAILY, MissionActionTypeEnum.WIN_GAME);
            PlayerMissionEntity mission = playerMission(tmpl, MissionStatusEnum.COMPLETED, 3);
            UUID missionId = mission.getId();

            PlayerMissionBonusEntity bonus = PlayerMissionBonusEntity.builder()
                    .id(UUID.randomUUID())
                    .player(player)
                    .category(MissionCategoryEnum.DAILY)
                    .cycleStart(missionService.getCurrentDailyCycleStart())
                    .status(MissionBonusStatusEnum.UNLOCKED)
                    .build();

            when(playerMissionRepository.findById(missionId)).thenReturn(Optional.of(mission));
            when(levelService.addExperience(any(), anyInt())).thenReturn(false);
            when(playerMissionRepository.countByPlayerCategoryAndStatus(
                    eq(playerId), eq(MissionCategoryEnum.DAILY), any(), eq(MissionStatusEnum.CLAIMED)))
                    .thenReturn(5L);
            when(bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(
                    eq(playerId), eq(MissionCategoryEnum.DAILY), any()))
                    .thenReturn(Optional.of(bonus));

            PlayerMissionClaimResponseDto result = missionService.claimPlayerMission(missionId, playerId);

            // bonus is UNLOCKED (not LOCKED) so save should NOT be called for the bonus
            assertThat(result.bonusUnlocked()).isTrue();
            verify(bonusRepository, never()).save(any());
        }
    }
}
