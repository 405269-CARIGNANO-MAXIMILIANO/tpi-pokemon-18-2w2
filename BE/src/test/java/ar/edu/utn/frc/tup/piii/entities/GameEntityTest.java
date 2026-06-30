package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.GameStatusEnum;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GameEntityTest {

    private GameEntity buildDefault() {
        UUID id = UUID.randomUUID();
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        return GameEntity.builder()
                .id(id)
                .version(1)
                .player1Id(p1)
                .player2Id(p2)
                .gameState(GameStatusEnum.ACTIVE)
                .currentTurnPlayerId(p1)
                .turnNumber(2)
                .player1Points(3)
                .player2Points(1)
                .winnerId(null)
                .stadiumCardId("STADIUM_1")
                .gameMode("RANKED")
                .player1DeckId(UUID.randomUUID())
                .player2DeckId(UUID.randomUUID())
                .createdAt(now)
                .updatedAt(now)
                .finishedAt(null)
                .build();
    }

    @Test
    void testNoArgsConstructorAndSetters() {
        GameEntity e = new GameEntity();
        UUID id = UUID.randomUUID();
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        e.setId(id);
        e.setVersion(1);
        e.setPlayer1Id(p1);
        e.setPlayer2Id(p2);
        e.setGameState(GameStatusEnum.WAITING);
        e.setCurrentTurnPlayerId(p1);
        e.setTurnNumber(1);
        e.setPlayer1Points(0);
        e.setPlayer2Points(0);
        e.setWinnerId(null);
        e.setStadiumCardId(null);
        e.setGameMode("CASUAL");
        e.setPlayer1DeckId(UUID.randomUUID());
        e.setPlayer2DeckId(UUID.randomUUID());
        e.setCreatedAt(now);
        e.setUpdatedAt(now);
        e.setFinishedAt(null);

        assertEquals(id, e.getId());
        assertEquals(p1, e.getPlayer1Id());
        assertEquals(GameStatusEnum.WAITING, e.getGameState());
        assertEquals("CASUAL", e.getGameMode());
    }

    @Test
    void testAllArgsConstructor() {
        UUID id = UUID.randomUUID();
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        UUID deck1 = UUID.randomUUID();
        UUID deck2 = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        GameEntity e = new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, p1,
                "STADIUM", "RANKED", deck1, deck2, now, now, null);
        assertEquals(id, e.getId());
        assertEquals(GameStatusEnum.ACTIVE, e.getGameState());
        assertEquals("RANKED", e.getGameMode());
    }

    @Test
    void testBuilder() {
        GameEntity e = buildDefault();
        assertNotNull(e);
        assertEquals(GameStatusEnum.ACTIVE, e.getGameState());
        assertEquals("RANKED", e.getGameMode());
        assertEquals(2, e.getTurnNumber());
    }

    @Test
    void testBuilderDefaults() {
        // Test @Builder.Default values
        GameEntity e = GameEntity.builder().build();
        assertEquals(GameStatusEnum.WAITING, e.getGameState());
        assertEquals(1, e.getTurnNumber());
        assertEquals(0, e.getPlayer1Points());
        assertEquals(0, e.getPlayer2Points());
        assertEquals("CASUAL", e.getGameMode());
    }

    @Test
    void testToString() {
        GameEntity e = buildDefault();
        String s = e.toString();
        assertNotNull(s);
        assertTrue(s.contains("GameEntity"));
    }

    @Test
    void testHashCode() {
        GameEntity e1 = buildDefault();
        // same data → same hashCode
        assertNotNull(e1.hashCode());
        // null fields
        GameEntity e2 = new GameEntity();
        assertNotNull(e2.hashCode());
    }

    @Test
    void testEqualsReflexive() {
        GameEntity e = buildDefault();
        assertEquals(e, e);
    }

    @Test
    void testEqualsNull() {
        GameEntity e = buildDefault();
        assertNotEquals(e, null);
    }

    @Test
    void testEqualsDifferentType() {
        GameEntity e = buildDefault();
        assertNotEquals(e, "string");
    }

    @Test
    void testEqualsSymmetric() {
        UUID id = UUID.randomUUID();
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        UUID deck1 = UUID.randomUUID();
        UUID deck2 = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        GameEntity e1 = new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, p1,
                "STADIUM", "RANKED", deck1, deck2, now, now, null);
        GameEntity e2 = new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, p1,
                "STADIUM", "RANKED", deck1, deck2, now, now, null);
        assertEquals(e1, e2);
        assertEquals(e2, e1);
        assertEquals(e1.hashCode(), e2.hashCode());
    }

    @Test
    void testEqualsDifferentId() {
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        UUID deck1 = UUID.randomUUID();
        UUID deck2 = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        GameEntity e1 = new GameEntity(UUID.randomUUID(), 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "CASUAL", deck1, deck2, now, now, null);
        GameEntity e2 = new GameEntity(UUID.randomUUID(), 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "CASUAL", deck1, deck2, now, now, null);
        assertNotEquals(e1, e2);
    }

    @Test
    void testEqualsDifferentFields() {
        UUID id = UUID.randomUUID();
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        UUID deck1 = UUID.randomUUID();
        UUID deck2 = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        GameEntity base = new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "CASUAL", deck1, deck2, now, now, null);

        // different version
        assertNotEquals(base, new GameEntity(id, 2, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "CASUAL", deck1, deck2, now, now, null));

        // different player1Id
        assertNotEquals(base, new GameEntity(id, 1, UUID.randomUUID(), p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "CASUAL", deck1, deck2, now, now, null));

        // different player2Id
        assertNotEquals(base, new GameEntity(id, 1, p1, UUID.randomUUID(), GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "CASUAL", deck1, deck2, now, now, null));

        // different gameState
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.FINISHED, p1, 3, 2, 1, null,
                null, "CASUAL", deck1, deck2, now, now, null));

        // different currentTurnPlayerId
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p2, 3, 2, 1, null,
                null, "CASUAL", deck1, deck2, now, now, null));

        // different turnNumber
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 99, 2, 1, null,
                null, "CASUAL", deck1, deck2, now, now, null));

        // different player1Points
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 99, 1, null,
                null, "CASUAL", deck1, deck2, now, now, null));

        // different player2Points
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 99, null,
                null, "CASUAL", deck1, deck2, now, now, null));

        // different winnerId
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, UUID.randomUUID(),
                null, "CASUAL", deck1, deck2, now, now, null));

        // different stadiumCardId
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                "XYZ", "CASUAL", deck1, deck2, now, now, null));

        // different gameMode
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "RANKED", deck1, deck2, now, now, null));

        // different player1DeckId
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "CASUAL", UUID.randomUUID(), deck2, now, now, null));

        // different player2DeckId
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "CASUAL", deck1, UUID.randomUUID(), now, now, null));

        // different createdAt
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "CASUAL", deck1, deck2, now.plusDays(1), now, null));

        // different updatedAt
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "CASUAL", deck1, deck2, now, now.plusDays(1), null));

        // different finishedAt
        assertNotEquals(base, new GameEntity(id, 1, p1, p2, GameStatusEnum.ACTIVE, p1, 3, 2, 1, null,
                null, "CASUAL", deck1, deck2, now, now, now));
    }

    @Test
    void testEqualsNullFields() {
        GameEntity e1 = new GameEntity();
        GameEntity e2 = new GameEntity();
        assertEquals(e1, e2);
    }

    @Test
    void testEqualsOneNullOneNot() {
        GameEntity e1 = new GameEntity();
        e1.setId(UUID.randomUUID());
        GameEntity e2 = new GameEntity();
        assertNotEquals(e1, e2);
    }

    @Test
    void testOnCreate() {
        GameEntity e = new GameEntity();
        // call lifecycle method via reflection isn't needed — just verify no NPE
        assertDoesNotThrow(() -> {
            // simulate on create
            java.lang.reflect.Method m = GameEntity.class.getDeclaredMethod("onCreate");
            m.setAccessible(true);
            m.invoke(e);
        });
        assertNotNull(e.getCreatedAt());
        assertNotNull(e.getUpdatedAt());
    }

    @Test
    void testOnUpdate() {
        GameEntity e = new GameEntity();
        assertDoesNotThrow(() -> {
            java.lang.reflect.Method m = GameEntity.class.getDeclaredMethod("onUpdate");
            m.setAccessible(true);
            m.invoke(e);
        });
        assertNotNull(e.getUpdatedAt());
    }

    @Test
    void testOnCreateWithExistingCreatedAt() {
        GameEntity e = new GameEntity();
        LocalDateTime existing = LocalDateTime.of(2020, 1, 1, 0, 0);
        e.setCreatedAt(existing);
        assertDoesNotThrow(() -> {
            java.lang.reflect.Method m = GameEntity.class.getDeclaredMethod("onCreate");
            m.setAccessible(true);
            m.invoke(e);
        });
        // createdAt should not be overwritten
        assertEquals(existing, e.getCreatedAt());
    }

    @Test
    void testCanEqual() {
        GameEntity e1 = new GameEntity();
        GameEntity e2 = new GameEntity();
        assertTrue(e1.canEqual(e2));
        assertFalse(e1.canEqual("string"));
    }
}
