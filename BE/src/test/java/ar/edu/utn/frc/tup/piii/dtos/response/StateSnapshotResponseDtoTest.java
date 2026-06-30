package ar.edu.utn.frc.tup.piii.dtos.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StateSnapshotResponseDtoTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonNode node(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private StateSnapshotResponseDto buildDefault() {
        return StateSnapshotResponseDto.builder()
                .snapshotId(UUID.randomUUID())
                .gameId(UUID.randomUUID())
                .sequenceNumber(1)
                .gameState(node("{}"))
                .version(1)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void testBuilder() {
        StateSnapshotResponseDto dto = buildDefault();
        assertNotNull(dto);
        assertNotNull(dto.getSnapshotId());
        assertNotNull(dto.getGameId());
        assertEquals(1, dto.getSequenceNumber());
    }

    @Test
    void testSettersAndGetters() {
        StateSnapshotResponseDto dto = buildDefault();
        UUID newId = UUID.randomUUID();
        dto.setSnapshotId(newId);
        dto.setGameId(newId);
        dto.setSequenceNumber(5);
        dto.setGameState(null);
        dto.setVersion(2);
        dto.setCreatedAt(null);

        assertEquals(newId, dto.getSnapshotId());
        assertEquals(5, dto.getSequenceNumber());
        assertNull(dto.getGameState());
    }

    @Test
    void testToString() {
        String s = buildDefault().toString();
        assertNotNull(s);
        assertTrue(s.contains("StateSnapshotResponseDto"));
    }

    @Test
    void testHashCode() {
        assertNotNull(buildDefault().hashCode());
        // null fields
        StateSnapshotResponseDto empty = StateSnapshotResponseDto.builder().build();
        assertNotNull(empty.hashCode());
    }

    @Test
    void testEqualsReflexive() {
        StateSnapshotResponseDto dto = buildDefault();
        assertEquals(dto, dto);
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
        UUID sid = UUID.randomUUID();
        UUID gid = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        JsonNode n = node("{}");

        StateSnapshotResponseDto d1 = StateSnapshotResponseDto.builder()
                .snapshotId(sid).gameId(gid).sequenceNumber(1).gameState(n).version(1).createdAt(now).build();
        StateSnapshotResponseDto d2 = StateSnapshotResponseDto.builder()
                .snapshotId(sid).gameId(gid).sequenceNumber(1).gameState(n).version(1).createdAt(now).build();

        assertEquals(d1, d2);
        assertEquals(d1.hashCode(), d2.hashCode());
    }

    @Test
    void testEqualsDifferentFields() {
        UUID sid = UUID.randomUUID();
        UUID gid = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        JsonNode n = node("{}");

        StateSnapshotResponseDto base = StateSnapshotResponseDto.builder()
                .snapshotId(sid).gameId(gid).sequenceNumber(1).gameState(n).version(1).createdAt(now).build();

        assertNotEquals(base, StateSnapshotResponseDto.builder()
                .snapshotId(UUID.randomUUID()).gameId(gid).sequenceNumber(1).gameState(n).version(1).createdAt(now).build());
        assertNotEquals(base, StateSnapshotResponseDto.builder()
                .snapshotId(sid).gameId(UUID.randomUUID()).sequenceNumber(1).gameState(n).version(1).createdAt(now).build());
        assertNotEquals(base, StateSnapshotResponseDto.builder()
                .snapshotId(sid).gameId(gid).sequenceNumber(99).gameState(n).version(1).createdAt(now).build());
        assertNotEquals(base, StateSnapshotResponseDto.builder()
                .snapshotId(sid).gameId(gid).sequenceNumber(1).gameState(null).version(1).createdAt(now).build());
        assertNotEquals(base, StateSnapshotResponseDto.builder()
                .snapshotId(sid).gameId(gid).sequenceNumber(1).gameState(n).version(9).createdAt(now).build());
        assertNotEquals(base, StateSnapshotResponseDto.builder()
                .snapshotId(sid).gameId(gid).sequenceNumber(1).gameState(n).version(1).createdAt(now.plusDays(1)).build());
    }

    @Test
    void testEqualsNullFields() {
        StateSnapshotResponseDto e1 = StateSnapshotResponseDto.builder().build();
        StateSnapshotResponseDto e2 = StateSnapshotResponseDto.builder().build();
        assertEquals(e1, e2);
    }
}
