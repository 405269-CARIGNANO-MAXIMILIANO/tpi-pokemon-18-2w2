package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.StateSnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for StateSnapshotEntity.
 */
public interface StateSnapshotJpaRepository extends JpaRepository<StateSnapshotEntity, UUID> {

    @Query("SELECT s FROM StateSnapshotEntity s WHERE s.gameId = :gameId ORDER BY s.sequenceNumber DESC LIMIT 1")
    Optional<StateSnapshotEntity> findLatestByGameId(@Param("gameId") UUID gameId);

    @Query("SELECT s FROM StateSnapshotEntity s WHERE s.gameId = :gameId AND s.sequenceNumber > :afterSequence ORDER BY s.sequenceNumber ASC")
    List<StateSnapshotEntity> findByGameIdAndSequenceNumberGreaterThan(
            @Param("gameId") UUID gameId,
            @Param("afterSequence") Integer afterSequence);

    @Modifying
    @Query(value = """
            DELETE FROM state_snapshots
            WHERE game_id = :gameId
            AND id NOT IN (
                SELECT id FROM state_snapshots
                WHERE game_id = :gameId
                ORDER BY sequence_number DESC
                LIMIT :keepLast
            )
            """, nativeQuery = true)
    int deleteOldSnapshots(@Param("gameId") UUID gameId, @Param("keepLast") int keepLast);
}
