package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StateSnapshotEntityTest {

    private StateSnapshotEntity buildDefault() {
        StateSnapshotEntity e = new StateSnapshotEntity();
        e.setId(UUID.randomUUID());
        e.setGameId(UUID.randomUUID());
        e.setSequenceNumber(1);
        e.setStateData("{\"key\":\"value\"}");
        e.setVersion(1);
        e.setCreatedAt(LocalDateTime.now());
        return e;
    }

    @Test
    void testSettersAndGetters() {
        StateSnapshotEntity e = buildDefault();
        assertNotNull(e.getId());
        assertNotNull(e.getGameId());
        assertEquals(1, e.getSequenceNumber());
        assertEquals("{\"key\":\"value\"}", e.getStateData());
        assertEquals(1, e.getVersion());
        assertNotNull(e.getCreatedAt());
    }

    @Test
    void testToString() {
        String s = buildDefault().toString();
        assertNotNull(s);
        assertTrue(s.contains("StateSnapshotEntity"));
    }

    @Test
    void testHashCode() {
        assertNotNull(buildDefault().hashCode());
        assertNotNull(new StateSnapshotEntity().hashCode());
    }

    @Test
    void testEqualsReflexive() {
        StateSnapshotEntity e = buildDefault();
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

        StateSnapshotEntity e1 = new StateSnapshotEntity();
        e1.setId(id); e1.setGameId(gameId); e1.setSequenceNumber(1);
        e1.setStateData("{}"); e1.setVersion(1); e1.setCreatedAt(now);

        StateSnapshotEntity e2 = new StateSnapshotEntity();
        e2.setId(id); e2.setGameId(gameId); e2.setSequenceNumber(1);
        e2.setStateData("{}"); e2.setVersion(1); e2.setCreatedAt(now);

        assertEquals(e1, e2);
        assertEquals(e1.hashCode(), e2.hashCode());
    }

    @Test
    void testEqualsDifferentFields() {
        UUID id = UUID.randomUUID();
        UUID gameId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        StateSnapshotEntity base = new StateSnapshotEntity();
        base.setId(id); base.setGameId(gameId); base.setSequenceNumber(1);
        base.setStateData("{}"); base.setVersion(1); base.setCreatedAt(now);

        StateSnapshotEntity diffId = new StateSnapshotEntity();
        diffId.setId(UUID.randomUUID()); diffId.setGameId(gameId); diffId.setSequenceNumber(1);
        diffId.setStateData("{}"); diffId.setVersion(1); diffId.setCreatedAt(now);
        assertNotEquals(base, diffId);

        StateSnapshotEntity diffGameId = new StateSnapshotEntity();
        diffGameId.setId(id); diffGameId.setGameId(UUID.randomUUID()); diffGameId.setSequenceNumber(1);
        diffGameId.setStateData("{}"); diffGameId.setVersion(1); diffGameId.setCreatedAt(now);
        assertNotEquals(base, diffGameId);

        StateSnapshotEntity diffSeq = new StateSnapshotEntity();
        diffSeq.setId(id); diffSeq.setGameId(gameId); diffSeq.setSequenceNumber(99);
        diffSeq.setStateData("{}"); diffSeq.setVersion(1); diffSeq.setCreatedAt(now);
        assertNotEquals(base, diffSeq);

        StateSnapshotEntity diffData = new StateSnapshotEntity();
        diffData.setId(id); diffData.setGameId(gameId); diffData.setSequenceNumber(1);
        diffData.setStateData("{\"x\":1}"); diffData.setVersion(1); diffData.setCreatedAt(now);
        assertNotEquals(base, diffData);

        StateSnapshotEntity diffVer = new StateSnapshotEntity();
        diffVer.setId(id); diffVer.setGameId(gameId); diffVer.setSequenceNumber(1);
        diffVer.setStateData("{}"); diffVer.setVersion(2); diffVer.setCreatedAt(now);
        assertNotEquals(base, diffVer);

        StateSnapshotEntity diffAt = new StateSnapshotEntity();
        diffAt.setId(id); diffAt.setGameId(gameId); diffAt.setSequenceNumber(1);
        diffAt.setStateData("{}"); diffAt.setVersion(1); diffAt.setCreatedAt(now.plusDays(1));
        assertNotEquals(base, diffAt);
    }

    @Test
    void testEqualsNullFields() {
        StateSnapshotEntity e1 = new StateSnapshotEntity();
        StateSnapshotEntity e2 = new StateSnapshotEntity();
        assertEquals(e1, e2);
    }
}
