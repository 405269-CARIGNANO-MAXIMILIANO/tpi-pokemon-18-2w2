package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerMissionEntity;
import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionStatusEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface PlayerMissionRepository extends JpaRepository<PlayerMissionEntity, UUID> {

    @Query("SELECT pm FROM PlayerMissionEntity pm JOIN pm.template t " +
           "WHERE pm.player.id = :playerId AND t.category = :category " +
           "AND pm.cycleStart = :cycleStart")
    List<PlayerMissionEntity> findByCategoryAndCycle(
            @Param("playerId") UUID playerId,
            @Param("category") MissionCategoryEnum category,
            @Param("cycleStart") LocalDateTime cycleStart);

    @Query("SELECT pm FROM PlayerMissionEntity pm JOIN pm.template t " +
           "WHERE pm.player.id = :playerId AND t.actionType = :actionType " +
           "AND pm.status = :status AND pm.cycleStart IN :cycleStarts")
    List<PlayerMissionEntity> findActiveByPlayerAndActionType(
            @Param("playerId") UUID playerId,
            @Param("actionType") MissionActionTypeEnum actionType,
            @Param("status") MissionStatusEnum status,
            @Param("cycleStarts") List<LocalDateTime> cycleStarts);

    @Query("SELECT COUNT(pm) FROM PlayerMissionEntity pm JOIN pm.template t " +
           "WHERE pm.player.id = :playerId AND t.category = :category " +
           "AND pm.cycleStart = :cycleStart AND pm.status = :status")
    long countByPlayerCategoryAndStatus(
            @Param("playerId") UUID playerId,
            @Param("category") MissionCategoryEnum category,
            @Param("cycleStart") LocalDateTime cycleStart,
            @Param("status") MissionStatusEnum status);

    @Modifying
    @Query("DELETE FROM PlayerMissionEntity pm WHERE pm.status IN :statuses AND pm.cycleStart < :cutoff")
    void deleteExpiredMissions(
            @Param("statuses") List<MissionStatusEnum> statuses,
            @Param("cutoff") LocalDateTime cutoff);
}
