package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.MissionsEntity;
import ar.edu.utn.frc.tup.piii.enums.MissionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MissionsRepository extends JpaRepository<MissionsEntity, UUID> {
     List<MissionsEntity> findByPlayerId(UUID playerId);

    List<MissionsEntity> findByPlayerIdAndCompleted(UUID playerId, boolean completed);

    boolean existsByPlayerIdAndMissionTypeAndCompleted(
            UUID playerId,
            MissionType missionType,
            boolean completed
    );
}
