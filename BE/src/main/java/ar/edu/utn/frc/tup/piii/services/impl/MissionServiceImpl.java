package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.MissionBonusStatusDto;
import ar.edu.utn.frc.tup.piii.dtos.response.MissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.MissionResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerMissionClaimResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerMissionResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerMissionsOverviewDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerMissionBonusEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerMissionEntity;
import ar.edu.utn.frc.tup.piii.entities.MissionTemplateEntity;
import ar.edu.utn.frc.tup.piii.enums.MissionBonusStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.repositories.MissionTemplateRepository;
import ar.edu.utn.frc.tup.piii.repositories.MissionsRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerMissionBonusRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerMissionRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.LevelService;
import ar.edu.utn.frc.tup.piii.services.MissionService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MissionServiceImpl implements MissionService {

    private static final int MISSIONS_PER_CYCLE = 5;
    private static final int DAILY_BONUS_CREDITS = 80;
    private static final int DAILY_BONUS_EXP = 100;
    private static final int WEEKLY_BONUS_CREDITS = 200;
    private static final int WEEKLY_BONUS_EXP = 250;

    private final MissionsRepository missionRepository;
    private final MissionTemplateRepository templateRepository;
    private final PlayerMissionRepository playerMissionRepository;
    private final PlayerMissionBonusRepository bonusRepository;
    private final PlayerRepository playerRepository;
    private final LevelService levelService;
    private final PlayerService playerService;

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
        var mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new IllegalArgumentException("Mission not found with id=" + missionId));

        if (!mission.getPlayer().getId().equals(playerId)) {
            throw new IllegalArgumentException(
                    "Mission with id=" + missionId + " does not belong to player with id=" + playerId);
        }
        if (mission.isCompleted()) {
            throw new IllegalStateException("Mission with id=" + missionId + " has already been claimed");
        }
        if (mission.getCurrentValue() < mission.getTargetValue()) {
            throw new IllegalStateException(
                    "Mission with id=" + missionId + " is not completed yet. Progress: " +
                    mission.getCurrentValue() + "/" + mission.getTargetValue());
        }

        mission.setCompleted(true);
        mission.setCompletedAt(LocalDateTime.now());
        missionRepository.save(mission);

        boolean leveledUp = levelService.addExperience(playerId, mission.getXpReward());
        return new MissionClaimResponseDto(mission.getId(), mission.getXpReward(), leveledUp);
    }

    @Override
    @Transactional
    public PlayerMissionsOverviewDto getPlayerMissionsOverview(UUID playerId) {
        PlayerEntity player = findPlayer(playerId);

        LocalDateTime dailyCycleStart = getCurrentDailyCycleStart();
        LocalDateTime weeklyCycleStart = getCurrentWeeklyCycleStart();

        List<PlayerMissionEntity> daily = getOrAssignMissions(player, MissionCategoryEnum.DAILY, dailyCycleStart);
        List<PlayerMissionEntity> weekly = getOrAssignMissions(player, MissionCategoryEnum.WEEKLY, weeklyCycleStart);

        MissionBonusStatusDto dailyBonus = getBonusDto(playerId, MissionCategoryEnum.DAILY, dailyCycleStart);
        MissionBonusStatusDto weeklyBonus = getBonusDto(playerId, MissionCategoryEnum.WEEKLY, weeklyCycleStart);

        return new PlayerMissionsOverviewDto(
                daily.stream().map(this::toDto).toList(),
                weekly.stream().map(this::toDto).toList(),
                dailyBonus,
                weeklyBonus
        );
    }

    @Override
    @Transactional
    public PlayerMissionClaimResponseDto claimPlayerMission(UUID missionId, UUID playerId) {
        PlayerMissionEntity mission = playerMissionRepository.findById(missionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Mission not found with id=" + missionId));

        if (!mission.getPlayer().getId().equals(playerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Mission does not belong to this player");
        }
        if (mission.getStatus() == MissionStatusEnum.CLAIMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Mission has already been claimed");
        }
        if (mission.getStatus() != MissionStatusEnum.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Mission is not completed yet. Progress: " +
                    mission.getCurrentProgress() + "/" + mission.getTemplate().getTargetValue());
        }

        mission.setStatus(MissionStatusEnum.CLAIMED);
        mission.setClaimedAt(LocalDateTime.now());
        playerMissionRepository.save(mission);

        int credits = mission.getTemplate().getCreditsReward();
        int exp = mission.getTemplate().getExpReward();
        playerService.addCredits(playerId, credits);
        boolean leveledUp = levelService.addExperience(playerId, exp);

        boolean bonusUnlocked = checkAndUnlockBonus(playerId, mission.getTemplate().getCategory(),
                mission.getCycleStart());

        return new PlayerMissionClaimResponseDto(missionId, credits, exp, leveledUp, bonusUnlocked);
    }

    @Override
    @Transactional
    public PlayerMissionClaimResponseDto claimBonus(UUID playerId, MissionCategoryEnum category) {
        LocalDateTime cycleStart = category == MissionCategoryEnum.DAILY
                ? getCurrentDailyCycleStart()
                : getCurrentWeeklyCycleStart();

        PlayerMissionBonusEntity bonus = bonusRepository
                .findByPlayer_IdAndCategoryAndCycleStart(playerId, category, cycleStart)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Bonus not found for category " + category));

        if (bonus.getStatus() == MissionBonusStatusEnum.LOCKED) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Bonus is still locked. Claim all 5 missions first.");
        }
        if (bonus.getStatus() == MissionBonusStatusEnum.CLAIMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bonus has already been claimed.");
        }

        bonus.setStatus(MissionBonusStatusEnum.CLAIMED);
        bonus.setClaimedAt(LocalDateTime.now());
        bonusRepository.save(bonus);

        int credits = category == MissionCategoryEnum.DAILY ? DAILY_BONUS_CREDITS : WEEKLY_BONUS_CREDITS;
        int exp = category == MissionCategoryEnum.DAILY ? DAILY_BONUS_EXP : WEEKLY_BONUS_EXP;
        playerService.addCredits(playerId, credits);
        boolean leveledUp = levelService.addExperience(playerId, exp);

        return new PlayerMissionClaimResponseDto(null, credits, exp, leveledUp, false);
    }

    @Override
    @Transactional
    public void resetDailyMissions() {
        LocalDateTime currentCycleStart = getCurrentDailyCycleStart();
        playerMissionRepository.deleteExpiredMissions(
                List.of(MissionStatusEnum.IN_PROGRESS, MissionStatusEnum.COMPLETED),
                currentCycleStart);
        bonusRepository.deleteExpiredBonuses(
                List.of(MissionBonusStatusEnum.LOCKED, MissionBonusStatusEnum.UNLOCKED),
                currentCycleStart);
    }

    @Override
    @Transactional
    public void resetWeeklyMissions() {
        LocalDateTime currentCycleStart = getCurrentWeeklyCycleStart();
        playerMissionRepository.deleteExpiredMissions(
                List.of(MissionStatusEnum.IN_PROGRESS, MissionStatusEnum.COMPLETED),
                currentCycleStart);
        bonusRepository.deleteExpiredBonuses(
                List.of(MissionBonusStatusEnum.LOCKED, MissionBonusStatusEnum.UNLOCKED),
                currentCycleStart);
    }

    // --- helpers ---

    public LocalDateTime getCurrentDailyCycleStart() {
        return LocalDate.now().atStartOfDay();
    }

    public LocalDateTime getCurrentWeeklyCycleStart() {
        return LocalDate.now().with(DayOfWeek.MONDAY).atStartOfDay();
    }

    private PlayerEntity findPlayer(UUID playerId) {
        return playerRepository.findById(playerId)
                .orElseThrow(() -> new UsernameNotFoundException("Player not found with id=" + playerId));
    }

    private List<PlayerMissionEntity> getOrAssignMissions(PlayerEntity player,
                                                           MissionCategoryEnum category,
                                                           LocalDateTime cycleStart) {
        List<PlayerMissionEntity> existing = new ArrayList<>(playerMissionRepository
                .findByCategoryAndCycle(player.getId(), category, cycleStart));

        if (existing.size() >= MISSIONS_PER_CYCLE) {
            return existing;
        }

        // Some missions are missing for this cycle — fill in the gap.
        // This handles the case where initial assignment was partial or missions were cleaned up.
        Set<UUID> existingTemplateIds = existing.stream()
                .map(m -> m.getTemplate().getId())
                .collect(java.util.stream.Collectors.toSet());

        List<MissionTemplateEntity> pool = new ArrayList<>(
                templateRepository.findByCategoryAndIsActiveTrue(category));
        pool.removeIf(t -> existingTemplateIds.contains(t.getId()));
        Collections.shuffle(pool);

        int needed = MISSIONS_PER_CYCLE - existing.size();
        EnergyTypeEnum[] energyTypes = EnergyTypeEnum.values();
        Random random = new Random();

        List<PlayerMissionEntity> newMissions = pool.stream()
                .limit(needed)
                .map(template -> {
                    String resolvedParam = null;
                    if (template.getActionType() == MissionActionTypeEnum.PLAY_TYPE_SPECIALIST) {
                        resolvedParam = energyTypes[random.nextInt(energyTypes.length)].name();
                    }
                    return PlayerMissionEntity.builder()
                            .player(player)
                            .template(template)
                            .currentProgress(0)
                            .status(MissionStatusEnum.IN_PROGRESS)
                            .cycleStart(cycleStart)
                            .resolvedParam(resolvedParam)
                            .build();
                })
                .toList();

        if (!newMissions.isEmpty()) {
            playerMissionRepository.saveAll(newMissions);
            existing.addAll(newMissions);
        }

        // Ensure the bonus record exists for this cycle
        bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(player.getId(), category, cycleStart)
                .orElseGet(() -> bonusRepository.save(PlayerMissionBonusEntity.builder()
                        .player(player)
                        .category(category)
                        .cycleStart(cycleStart)
                        .status(MissionBonusStatusEnum.LOCKED)
                        .build()));

        return existing;
    }

    private boolean checkAndUnlockBonus(UUID playerId, MissionCategoryEnum category,
                                         LocalDateTime cycleStart) {
        long claimed = playerMissionRepository.countByPlayerCategoryAndStatus(
                playerId, category, cycleStart, MissionStatusEnum.CLAIMED);

        if (claimed < MISSIONS_PER_CYCLE) {
            return false;
        }

        bonusRepository.findByPlayer_IdAndCategoryAndCycleStart(playerId, category, cycleStart)
                .filter(b -> b.getStatus() == MissionBonusStatusEnum.LOCKED)
                .ifPresent(b -> {
                    b.setStatus(MissionBonusStatusEnum.UNLOCKED);
                    bonusRepository.save(b);
                });

        return true;
    }

    private MissionBonusStatusDto getBonusDto(UUID playerId, MissionCategoryEnum category,
                                               LocalDateTime cycleStart) {
        MissionBonusStatusEnum status = bonusRepository
                .findByPlayer_IdAndCategoryAndCycleStart(playerId, category, cycleStart)
                .map(PlayerMissionBonusEntity::getStatus)
                .orElse(MissionBonusStatusEnum.LOCKED);

        int credits = category == MissionCategoryEnum.DAILY ? DAILY_BONUS_CREDITS : WEEKLY_BONUS_CREDITS;
        int exp = category == MissionCategoryEnum.DAILY ? DAILY_BONUS_EXP : WEEKLY_BONUS_EXP;

        return new MissionBonusStatusDto(category, status, credits, exp);
    }

    private PlayerMissionResponseDto toDto(PlayerMissionEntity pm) {
        return new PlayerMissionResponseDto(
                pm.getId(),
                pm.getTemplate().getName(),
                pm.getTemplate().getDescription(),
                pm.getTemplate().getCategory(),
                pm.getCurrentProgress(),
                pm.getTemplate().getTargetValue(),
                pm.getStatus(),
                pm.getTemplate().getCreditsReward(),
                pm.getTemplate().getExpReward(),
                pm.getResolvedParam(),
                pm.getAssignedAt()
        );
    }
}
