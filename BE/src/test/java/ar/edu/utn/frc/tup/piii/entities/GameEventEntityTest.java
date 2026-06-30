package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GameEventEntityTest {

    private GameEventEntity buildDefault() {
        return GameEventEntity.builder()
                .id(UUID.randomUUID())
                .gameId(UUID.randomUUID())
                .sequenceNumber(1)
                .eventType(EventTypeEnum.CARD_DRAWN)
                .payload("{\"card\":\"pikachu\"}")
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void testNoArgsConstructorAndSetters() {
        GameEventEntity e = new GameEventEntity();
        UUID id = UUID.randomUUID();
        UUID gameId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        e.setId(id);
        e.setGameId(gameId);
        e.setSequenceNumber(2);
        e.setEventType(EventTypeEnum.TURN_STARTED);
        e.setPayload("{}");
        e.setCreatedAt(now);

        assertEquals(id, e.getId());
        assertEquals(EventTypeEnum.TURN_STARTED, e.getEventType());
    }

    @Test
    void testAllArgsConstructor() {
        UUID id = UUID.randomUUID();
        UUID gameId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        GameEventEntity e = new GameEventEntity(id, gameId, 1, EventTypeEnum.ATTACK_DECLARED, "{}", now);
        assertEquals(id, e.getId());
        assertEquals(EventTypeEnum.ATTACK_DECLARED, e.getEventType());
    }

    @Test
    void testBuilder() {
        GameEventEntity e = buildDefault();
        assertNotNull(e);
        assertEquals(EventTypeEnum.CARD_DRAWN, e.getEventType());
    }

    @Test
    void testToString() {
        String s = buildDefault().toString();
        assertNotNull(s);
        assertTrue(s.contains("GameEventEntity"));
    }

    @Test
    void testHashCode() {
        assertNotNull(buildDefault().hashCode());
        assertNotNull(new GameEventEntity().hashCode());
    }

    @Test
    void testEqualsReflexive() {
        GameEventEntity e = buildDefault();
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
        GameEventEntity e1 = new GameEventEntity(id, gameId, 1, EventTypeEnum.CARD_DRAWN, "{}", now);
        GameEventEntity e2 = new GameEventEntity(id, gameId, 1, EventTypeEnum.CARD_DRAWN, "{}", now);
        assertEquals(e1, e2);
        assertEquals(e1.hashCode(), e2.hashCode());
    }

    @Test
    void testEqualsDifferentFields() {
        UUID id = UUID.randomUUID();
        UUID gameId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        GameEventEntity base = new GameEventEntity(id, gameId, 1, EventTypeEnum.CARD_DRAWN, "{}", now);

        assertNotEquals(base, new GameEventEntity(UUID.randomUUID(), gameId, 1, EventTypeEnum.CARD_DRAWN, "{}", now));
        assertNotEquals(base, new GameEventEntity(id, UUID.randomUUID(), 1, EventTypeEnum.CARD_DRAWN, "{}", now));
        assertNotEquals(base, new GameEventEntity(id, gameId, 99, EventTypeEnum.CARD_DRAWN, "{}", now));
        assertNotEquals(base, new GameEventEntity(id, gameId, 1, EventTypeEnum.TURN_STARTED, "{}", now));
        assertNotEquals(base, new GameEventEntity(id, gameId, 1, EventTypeEnum.CARD_DRAWN, "{\"x\":1}", now));
        assertNotEquals(base, new GameEventEntity(id, gameId, 1, EventTypeEnum.CARD_DRAWN, "{}", now.plusDays(1)));
    }

    @Test
    void testEqualsNullFields() {
        assertEquals(new GameEventEntity(), new GameEventEntity());
    }
}
