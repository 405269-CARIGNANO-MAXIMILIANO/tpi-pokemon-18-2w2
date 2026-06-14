package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.model.DistributionStats;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.entities.CoinTossAuditEntity;
import ar.edu.utn.frc.tup.piii.repositories.CoinTossAuditRepository;
import ar.edu.utn.frc.tup.piii.services.CoinTossService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Provably-fair coin toss service for the Pokemon TCG engine.
 *
 * <p>Each toss or batch of tosses is tied to a seed (timestamp + UUID). The seed is
 * stored in the audit trail, enabling post-game verification via
 * {@link #verifyFairness(String, List)}: replaying the RNG with the stored seed must
 * produce the exact same sequence, proving no manipulation occurred.
 *
 * <p>Uses {@link java.util.Random} (not SecureRandom) to guarantee determinism given
 * the same seed — a requirement for reproducible testing and fairness auditing.
 *
 * <p>Coverage requirement: >= 90%.
 */
@Service
@RequiredArgsConstructor
public class CoinTossServiceImpl implements CoinTossService {

    private final CoinTossAuditRepository auditRepository;

    @Override
    @Transactional
    public CoinResultEnum tossCoin() {
        String seed = generateSeed();
        CoinResultEnum result = flip(new Random(seedToLong(seed)));
        persistAudit(null, seed, List.of(result));
        return result;
    }

    @Override
    @Transactional
    public CoinResultEnum tossCoin(UUID gameId) {
        String seed = generateSeed();
        CoinResultEnum result = flip(new Random(seedToLong(seed)));
        persistAudit(gameId, seed, List.of(result));
        return result;
    }

    @Override
    @Transactional
    public List<CoinResultEnum> tossFairCoin(int tosses) {
        String seed = generateSeed();
        List<CoinResultEnum> results = generateSequence(seed, tosses);
        persistAudit(null, seed, results);
        return results;
    }

    @Override
    @Transactional
    public List<CoinResultEnum> tossFairCoin(UUID gameId, int tosses) {
        String seed = generateSeed();
        List<CoinResultEnum> results = generateSequence(seed, tosses);
        persistAudit(gameId, seed, results);
        return results;
    }

    @Override
    public DistributionStats getDistributionStatistics(List<CoinResultEnum> tosses) {
        int total = tosses.size();
        if (total == 0) {
            return new DistributionStats(0, 0, 0, 0.0, 0.0, 0.0);
        }
        int heads = (int) tosses.stream().filter(r -> r == CoinResultEnum.HEADS).count();
        int tails = total - heads;
        double headsRatio = (double) heads / total;
        double biasScore = Math.abs(0.5 - headsRatio);
        return new DistributionStats(total, heads, tails,
                headsRatio * 100.0, (1.0 - headsRatio) * 100.0, biasScore);
    }

    @Override
    public boolean verifyFairness(String seed, List<CoinResultEnum> tosses) {
        Random rng = new Random(seedToLong(seed));
        for (CoinResultEnum expected : tosses) {
            if (flip(rng) != expected) {
                return false;
            }
        }
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CoinTossAuditEntity> getAuditTrail(UUID gameId) {
        return auditRepository.findByGameIdOrderBySequenceNumber(gameId);
    }

    private List<CoinResultEnum> generateSequence(String seed, int count) {
        Random rng = new Random(seedToLong(seed));
        List<CoinResultEnum> results = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            results.add(flip(rng));
        }
        return results;
    }

    private CoinResultEnum flip(Random rng) {
        return rng.nextBoolean() ? CoinResultEnum.HEADS : CoinResultEnum.TAILS;
    }

    private String generateSeed() {
        return System.currentTimeMillis() + "-" + UUID.randomUUID();
    }

    private long seedToLong(String seed) {
        return seed.chars().asLongStream().reduce(0L, (acc, c) -> acc * 31L + c);
    }

    private void persistAudit(UUID gameId, String seed, List<CoinResultEnum> results) {
        int nextSeq = gameId != null ? (int) auditRepository.countByGameId(gameId) + 1 : 1;
        LocalDateTime now = LocalDateTime.now();
        List<CoinTossAuditEntity> entities = new ArrayList<>(results.size());
        for (int i = 0; i < results.size(); i++) {
            CoinTossAuditEntity entity = new CoinTossAuditEntity();
            entity.setGameId(gameId);
            entity.setSeed(seed);
            entity.setResult(results.get(i).name());
            entity.setSequenceNumber(nextSeq + i);
            entity.setCreatedAt(now);
            entities.add(entity);
        }
        auditRepository.saveAll(entities);
    }
}
