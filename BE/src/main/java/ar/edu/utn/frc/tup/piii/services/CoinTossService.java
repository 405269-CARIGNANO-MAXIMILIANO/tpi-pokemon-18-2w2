package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.coin.CoinResult;
import ar.edu.utn.frc.tup.piii.engine.coin.DistributionStats;
import ar.edu.utn.frc.tup.piii.entities.CoinTossAuditEntity;
import ar.edu.utn.frc.tup.piii.repositories.CoinTossAuditRepository;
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
 * <p>Engine callers should prefer the game-aware overloads
 * ({@link #tossCoin(UUID)}, {@link #tossFairCoin(UUID, int)}) so every toss
 * is linked to its game in the audit trail.
 *
 * <p>Coverage requirement: >= 90%.
 */
@Service
@RequiredArgsConstructor
public class CoinTossService {

    private final CoinTossAuditRepository auditRepository;

    /**
     * Flips a single coin. Records in the audit trail without a game context.
     */
    @Transactional
    public CoinResult tossCoin() {
        String seed = generateSeed();
        CoinResult result = flip(new Random(seedToLong(seed)));
        persistAudit(null, seed, List.of(result));
        return result;
    }

    /**
     * Flips a single coin and links the result to {@code gameId} in the audit trail.
     */
    @Transactional
    public CoinResult tossCoin(UUID gameId) {
        String seed = generateSeed();
        CoinResult result = flip(new Random(seedToLong(seed)));
        persistAudit(gameId, seed, List.of(result));
        return result;
    }

    /**
     * Flips {@code tosses} coins using one shared seed, without a game context.
     * The whole batch is verifiable via {@link #verifyFairness(String, List)}.
     */
    @Transactional
    public List<CoinResult> tossFairCoin(int tosses) {
        String seed = generateSeed();
        List<CoinResult> results = generateSequence(seed, tosses);
        persistAudit(null, seed, results);
        return results;
    }

    /**
     * Flips {@code tosses} coins using one shared seed, linked to {@code gameId}.
     * The whole batch is verifiable via {@link #verifyFairness(String, List)}.
     */
    @Transactional
    public List<CoinResult> tossFairCoin(UUID gameId, int tosses) {
        String seed = generateSeed();
        List<CoinResult> results = generateSequence(seed, tosses);
        persistAudit(gameId, seed, results);
        return results;
    }

    /**
     * Computes heads/tails distribution and bias score for a list of tosses.
     *
     * @param tosses the results to analyse; must not be null
     * @return stats with percentages and a bias score in [0.0, 0.5]
     */
    public DistributionStats getDistributionStatistics(List<CoinResult> tosses) {
        int total = tosses.size();
        if (total == 0) {
            return new DistributionStats(0, 0, 0, 0.0, 0.0, 0.0);
        }
        int heads = (int) tosses.stream().filter(r -> r == CoinResult.HEADS).count();
        int tails = total - heads;
        double headsRatio = (double) heads / total;
        double biasScore = Math.abs(0.5 - headsRatio);
        return new DistributionStats(total, heads, tails,
                headsRatio * 100.0, (1.0 - headsRatio) * 100.0, biasScore);
    }

    /**
     * Replays the RNG for {@code seed} and checks whether it produces exactly {@code tosses}.
     *
     * @param seed   the seed stored in the audit trail when the tosses were generated
     * @param tosses the sequence to verify
     * @return {@code true} if the sequence is authentic (not manipulated)
     */
    public boolean verifyFairness(String seed, List<CoinResult> tosses) {
        Random rng = new Random(seedToLong(seed));
        for (CoinResult expected : tosses) {
            if (flip(rng) != expected) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns the full coin toss audit trail for a game, ordered by sequence number.
     */
    @Transactional(readOnly = true)
    public List<CoinTossAuditEntity> getAuditTrail(UUID gameId) {
        return auditRepository.findByGameIdOrderBySequenceNumber(gameId);
    }

    // --- private helpers ---

    private List<CoinResult> generateSequence(String seed, int count) {
        Random rng = new Random(seedToLong(seed));
        List<CoinResult> results = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            results.add(flip(rng));
        }
        return results;
    }

    private CoinResult flip(Random rng) {
        return rng.nextBoolean() ? CoinResult.HEADS : CoinResult.TAILS;
    }

    /** Seed format: {@code "<epochMillis>-<UUID>"}, e.g. {@code "1748467200000-550e8400-..."}. */
    private String generateSeed() {
        return System.currentTimeMillis() + "-" + UUID.randomUUID();
    }

    /**
     * Deterministic polynomial hash of the seed string into a {@code long}.
     * Same input always yields the same value, ensuring RNG reproducibility.
     */
    private long seedToLong(String seed) {
        return seed.chars().asLongStream().reduce(0L, (acc, c) -> acc * 31L + c);
    }

    private void persistAudit(UUID gameId, String seed, List<CoinResult> results) {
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
