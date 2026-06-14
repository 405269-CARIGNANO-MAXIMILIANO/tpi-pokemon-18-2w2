package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.engine.model.DistributionStats;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.entities.CoinTossAuditEntity;

import java.util.List;
import java.util.UUID;

/**
 * Contract for provably-fair coin toss operations with audit trail.
 */
public interface CoinTossService {

    CoinResultEnum tossCoin();

    CoinResultEnum tossCoin(UUID gameId);

    List<CoinResultEnum> tossFairCoin(int tosses);

    List<CoinResultEnum> tossFairCoin(UUID gameId, int tosses);

    DistributionStats getDistributionStatistics(List<CoinResultEnum> tosses);

    boolean verifyFairness(String seed, List<CoinResultEnum> tosses);

    List<CoinTossAuditEntity> getAuditTrail(UUID gameId);
}
