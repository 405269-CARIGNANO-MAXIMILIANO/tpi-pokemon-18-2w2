package ar.edu.utn.frc.tup.piii.dtos.common;

import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EventBatchItemTest {

    // EventBatchItem is @Value (immutable), uses builder
    private EventBatchItem buildDefault() {
        return EventBatchItem.builder()
                .gameId(UUID.randomUUID())
                .eventType(EventTypeEnum.CARD_DRAWN)
                .payload("somePayload")
                .build();
    }

    @Test
    void testBuilder() {
        EventBatchItem item = buildDefault();
        assertNotNull(item);
        assertNotNull(item.getGameId());
        assertEquals(EventTypeEnum.CARD_DRAWN, item.getEventType());
        assertEquals("somePayload", item.getPayload());
    }

    @Test
    void testBuilderNullFields() {
        EventBatchItem item = EventBatchItem.builder().build();
        assertNull(item.getGameId());
        assertNull(item.getEventType());
        assertNull(item.getPayload());
    }

    @Test
    void testToString() {
        String s = buildDefault().toString();
        assertNotNull(s);
        assertTrue(s.contains("EventBatchItem"));
    }

    @Test
    void testHashCode() {
        assertNotNull(buildDefault().hashCode());
        assertNotNull(EventBatchItem.builder().build().hashCode());
    }

    @Test
    void testEqualsReflexive() {
        EventBatchItem item = buildDefault();
        assertEquals(item, item);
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
        EventBatchItem i1 = EventBatchItem.builder().gameId(id).eventType(EventTypeEnum.CARD_DRAWN).payload("p").build();
        EventBatchItem i2 = EventBatchItem.builder().gameId(id).eventType(EventTypeEnum.CARD_DRAWN).payload("p").build();
        assertEquals(i1, i2);
        assertEquals(i1.hashCode(), i2.hashCode());
    }

    @Test
    void testEqualsDifferentFields() {
        UUID id = UUID.randomUUID();
        EventBatchItem base = EventBatchItem.builder().gameId(id).eventType(EventTypeEnum.CARD_DRAWN).payload("p").build();

        assertNotEquals(base, EventBatchItem.builder().gameId(UUID.randomUUID()).eventType(EventTypeEnum.CARD_DRAWN).payload("p").build());
        assertNotEquals(base, EventBatchItem.builder().gameId(id).eventType(EventTypeEnum.TURN_STARTED).payload("p").build());
        assertNotEquals(base, EventBatchItem.builder().gameId(id).eventType(EventTypeEnum.CARD_DRAWN).payload("other").build());
    }

    @Test
    void testEqualsNullFields() {
        EventBatchItem e1 = EventBatchItem.builder().build();
        EventBatchItem e2 = EventBatchItem.builder().build();
        assertEquals(e1, e2);
    }
}
