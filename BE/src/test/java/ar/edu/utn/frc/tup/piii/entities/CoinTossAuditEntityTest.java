package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CoinTossAuditEntityTest {

    private CoinTossAuditEntity buildDefault() {
        CoinTossAuditEntity e = new CoinTossAuditEntity();
        e.setId(UUID.randomUUID());
        e.setGameId(UUID.randomUUID());
        e.setSeed("seed123");
        e.setResult("HEADS");
        e.setSequenceNumber(1);
        e.setCreatedAt(LocalDateTime.now());
        return e;
    }

    @Test
    void testSettersAndGetters() {
        CoinTossAuditEntity e = buildDefault();
        assertNotNull(e.getId());
        assertNotNull(e.getGameId());
        assertEquals("seed123", e.getSeed());
        assertEquals("HEADS", e.getResult());
        assertEquals(1, e.getSequenceNumber());
        assertNotNull(e.getCreatedAt());
    }

    @Test
    void testToString() {
        String s = buildDefault().toString();
        assertNotNull(s);
        assertTrue(s.contains("CoinTossAuditEntity"));
    }

    @Test
    void testHashCode() {
        assertNotNull(buildDefault().hashCode());
        assertNotNull(new CoinTossAuditEntity().hashCode());
    }

    @Test
    void testEqualsReflexive() {
        CoinTossAuditEntity e = buildDefault();
        assertEquals(e, e);
    }

    @Test
    void testEqualsNull() {
        assertNotEquals(buildDefault(), null);
    }

    @Test
    void testEqualsDifferentType() {
        assertNotEquals(buildDefault(), "other");
    }

    @Test
    void testEqualsSymmetric() {
        UUID id = UUID.randomUUID();
        UUID gameId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        CoinTossAuditEntity e1 = new CoinTossAuditEntity();
        e1.setId(id); e1.setGameId(gameId); e1.setSeed("s"); e1.setResult("H"); e1.setSequenceNumber(1); e1.setCreatedAt(now);

        CoinTossAuditEntity e2 = new CoinTossAuditEntity();
        e2.setId(id); e2.setGameId(gameId); e2.setSeed("s"); e2.setResult("H"); e2.setSequenceNumber(1); e2.setCreatedAt(now);

        assertEquals(e1, e2);
        assertEquals(e1.hashCode(), e2.hashCode());
    }

    @Test
    void testEqualsDifferentFields() {
        UUID id = UUID.randomUUID();
        UUID gameId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        CoinTossAuditEntity base = new CoinTossAuditEntity();
        base.setId(id); base.setGameId(gameId); base.setSeed("s"); base.setResult("H"); base.setSequenceNumber(1); base.setCreatedAt(now);

        CoinTossAuditEntity diffId = new CoinTossAuditEntity();
        diffId.setId(UUID.randomUUID()); diffId.setGameId(gameId); diffId.setSeed("s"); diffId.setResult("H"); diffId.setSequenceNumber(1); diffId.setCreatedAt(now);
        assertNotEquals(base, diffId);

        CoinTossAuditEntity diffGameId = new CoinTossAuditEntity();
        diffGameId.setId(id); diffGameId.setGameId(UUID.randomUUID()); diffGameId.setSeed("s"); diffGameId.setResult("H"); diffGameId.setSequenceNumber(1); diffGameId.setCreatedAt(now);
        assertNotEquals(base, diffGameId);

        CoinTossAuditEntity diffSeed = new CoinTossAuditEntity();
        diffSeed.setId(id); diffSeed.setGameId(gameId); diffSeed.setSeed("other"); diffSeed.setResult("H"); diffSeed.setSequenceNumber(1); diffSeed.setCreatedAt(now);
        assertNotEquals(base, diffSeed);

        CoinTossAuditEntity diffResult = new CoinTossAuditEntity();
        diffResult.setId(id); diffResult.setGameId(gameId); diffResult.setSeed("s"); diffResult.setResult("T"); diffResult.setSequenceNumber(1); diffResult.setCreatedAt(now);
        assertNotEquals(base, diffResult);

        CoinTossAuditEntity diffSeq = new CoinTossAuditEntity();
        diffSeq.setId(id); diffSeq.setGameId(gameId); diffSeq.setSeed("s"); diffSeq.setResult("H"); diffSeq.setSequenceNumber(99); diffSeq.setCreatedAt(now);
        assertNotEquals(base, diffSeq);

        CoinTossAuditEntity diffAt = new CoinTossAuditEntity();
        diffAt.setId(id); diffAt.setGameId(gameId); diffAt.setSeed("s"); diffAt.setResult("H"); diffAt.setSequenceNumber(1); diffAt.setCreatedAt(now.plusDays(1));
        assertNotEquals(base, diffAt);
    }

    @Test
    void testEqualsNullFields() {
        assertEquals(new CoinTossAuditEntity(), new CoinTossAuditEntity());
    }
}
