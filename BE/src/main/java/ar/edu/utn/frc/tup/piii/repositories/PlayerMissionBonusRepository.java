package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerMissionBonusEntity;
import ar.edu.utn.frc.tup.piii.enums.MissionBonusStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlayerMissionBonusRepository extends JpaRepository<PlayerMissionBonusEntity, UUID> {

    Optional<PlayerMissionBonusEntity> findByPlayer_IdAndCategoryAndCycleStart(
            UUID playerId, MissionCategoryEnum category, LocalDateTime cycleStart);

    @Modifying
    @Query("DELETE FROM PlayerMissionBonusEntity b WHERE b.status IN :statuses AND b.cycleStart < :cutoff")
    void deleteExpiredBonuses(
            @Param("statuses") List<MissionBonusStatusEnum> statuses,
            @Param("cutoff") LocalDateTime cutoff);
}
