package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.TradeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TradeRepository extends JpaRepository<TradeEntity, UUID> {

    /**
     * Returns all trades where the given player is the offerer.
     */
    List<TradeEntity> findByOffererId(UUID offererId);

    /**
     * Returns all trades where the given player is the receiver.
     */
    List<TradeEntity> findByReceiverId(UUID receiverId);

    /**
     * Returns all trades (as offerer or receiver) for a player, newest first.
     */
    @Query("SELECT t FROM TradeEntity t WHERE t.offererId = :playerId OR t.receiverId = :playerId ORDER BY t.createdAt DESC")
    List<TradeEntity> findTradesForPlayer(@Param("playerId") UUID playerId);

    /**
     * Returns pending trades where the offerer offered the same card, excluding the resolved trade.
     * Used to auto-cancel stale offers after a trade is accepted.
     */
    @Query("SELECT t FROM TradeEntity t WHERE t.offererId = :offererId AND t.offeredCardId = :cardId AND t.status = 'PENDING' AND t.id <> :excludedId")
    List<TradeEntity> findPendingOffersByOffererAndCard(
            @Param("offererId") UUID offererId,
            @Param("cardId") String cardId,
            @Param("excludedId") UUID excludedId);
}
