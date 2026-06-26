package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.TradeEntity;
import ar.edu.utn.frc.tup.piii.enums.TradeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TradeRepository extends JpaRepository<TradeEntity, UUID> {

    List<TradeEntity> findByOffererIdAndStatus(UUID offererId, TradeStatus status);

    List<TradeEntity> findByStatus(TradeStatus status);

    @Query("SELECT t FROM TradeEntity t WHERE t.offererId = :playerId OR t.receiverId = :playerId ORDER BY t.createdAt DESC")
    List<TradeEntity> findHistoryForPlayer(@Param("playerId") UUID playerId);

    long countByOffererIdAndStatus(UUID offererId, TradeStatus status);
}
