package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.GameEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for GameEventEntity.
 */
public interface GameEventRepository extends JpaRepository<GameEventEntity, UUID> {

    List<GameEventEntity> findByGameIdAndSequenceNumberGreaterThanEqualOrderBySequenceNumberAsc(
        UUID gameId, Integer fromSequence);

    Optional<GameEventEntity> findTopByGameIdOrderBySequenceNumberDesc(UUID gameId);
}
