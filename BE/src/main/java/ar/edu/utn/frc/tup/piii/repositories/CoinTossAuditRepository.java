package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.CoinTossAuditEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for CoinTossAuditEntity.
 */
public interface CoinTossAuditRepository extends JpaRepository<CoinTossAuditEntity, UUID> {

    @Query("SELECT c FROM CoinTossAuditEntity c WHERE c.gameId = :gameId ORDER BY c.sequenceNumber ASC")
    List<CoinTossAuditEntity> findByGameIdOrderBySequenceNumber(@Param("gameId") UUID gameId);

    long countByGameId(UUID gameId);
}
