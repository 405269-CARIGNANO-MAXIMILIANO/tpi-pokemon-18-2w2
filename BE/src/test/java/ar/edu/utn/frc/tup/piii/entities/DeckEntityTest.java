package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DeckEntityTest {

    private DeckEntity buildDefault() {
        UUID id = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        return DeckEntity.builder()
                .id(id)
                .playerId(playerId)
                .name("Fire Deck")
                .cards(Arrays.asList("card1", "card2"))
                .cardCount(2)
                .energyTypeCount(1)
                .isValid(true)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    @Test
    void testNoArgsConstructorAndSetters() {
        DeckEntity e = new DeckEntity();
        UUID id = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        e.setId(id);
        e.setPlayerId(playerId);
        e.setName("Water Deck");
        e.setCards(List.of("cardA"));
        e.setCardCount(1);
        e.setEnergyTypeCount(1);
        e.setValid(false);
        e.setCreatedAt(now);
        e.setUpdatedAt(now);

        assertEquals(id, e.getId());
        assertEquals("Water Deck", e.getName());
        assertFalse(e.isValid());
    }

    @Test
    void testAllArgsConstructor() {
        UUID id = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        DeckEntity e = new DeckEntity(id, playerId, "Grass Deck", List.of("g1"), 1, 1, true, now, now);
        assertEquals(id, e.getId());
        assertEquals("Grass Deck", e.getName());
        assertTrue(e.isValid());
    }

    @Test
    void testBuilder() {
        DeckEntity e = buildDefault();
        assertNotNull(e);
        assertEquals("Fire Deck", e.getName());
        assertEquals(2, e.getCardCount());
    }

    @Test
    void testToString() {
        DeckEntity e = buildDefault();
        String s = e.toString();
        assertNotNull(s);
        assertTrue(s.contains("DeckEntity"));
    }

    @Test
    void testHashCode() {
        DeckEntity e1 = buildDefault();
        assertNotNull(e1.hashCode());
        DeckEntity e2 = new DeckEntity();
        assertNotNull(e2.hashCode());
    }

    @Test
    void testEqualsReflexive() {
        DeckEntity e = buildDefault();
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
        UUID playerId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<String> cards = List.of("c1");
        DeckEntity e1 = new DeckEntity(id, playerId, "D", cards, 1, 1, true, now, now);
        DeckEntity e2 = new DeckEntity(id, playerId, "D", cards, 1, 1, true, now, now);
        assertEquals(e1, e2);
        assertEquals(e1.hashCode(), e2.hashCode());
    }

    @Test
    void testEqualsDifferentFields() {
        UUID id = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<String> cards = List.of("c1");
        DeckEntity base = new DeckEntity(id, playerId, "D", cards, 1, 1, true, now, now);

        assertNotEquals(base, new DeckEntity(UUID.randomUUID(), playerId, "D", cards, 1, 1, true, now, now));
        assertNotEquals(base, new DeckEntity(id, UUID.randomUUID(), "D", cards, 1, 1, true, now, now));
        assertNotEquals(base, new DeckEntity(id, playerId, "Other", cards, 1, 1, true, now, now));
        assertNotEquals(base, new DeckEntity(id, playerId, "D", List.of("c2"), 1, 1, true, now, now));
        assertNotEquals(base, new DeckEntity(id, playerId, "D", cards, 99, 1, true, now, now));
        assertNotEquals(base, new DeckEntity(id, playerId, "D", cards, 1, 99, true, now, now));
        assertNotEquals(base, new DeckEntity(id, playerId, "D", cards, 1, 1, false, now, now));
        assertNotEquals(base, new DeckEntity(id, playerId, "D", cards, 1, 1, true, now.plusDays(1), now));
        assertNotEquals(base, new DeckEntity(id, playerId, "D", cards, 1, 1, true, now, now.plusDays(1)));
    }

    @Test
    void testEqualsNullFields() {
        DeckEntity e1 = new DeckEntity();
        DeckEntity e2 = new DeckEntity();
        assertEquals(e1, e2);
    }

    @Test
    void testEqualsOneNullId() {
        DeckEntity e1 = new DeckEntity();
        e1.setId(UUID.randomUUID());
        DeckEntity e2 = new DeckEntity();
        assertNotEquals(e1, e2);
    }

    @Test
    void testOnCreate() {
        DeckEntity e = new DeckEntity();
        assertDoesNotThrow(() -> {
            java.lang.reflect.Method m = DeckEntity.class.getDeclaredMethod("onCreate");
            m.setAccessible(true);
            m.invoke(e);
        });
        assertNotNull(e.getCreatedAt());
    }

    @Test
    void testOnUpdate() {
        DeckEntity e = new DeckEntity();
        assertDoesNotThrow(() -> {
            java.lang.reflect.Method m = DeckEntity.class.getDeclaredMethod("onUpdate");
            m.setAccessible(true);
            m.invoke(e);
        });
        assertNotNull(e.getUpdatedAt());
    }
}
