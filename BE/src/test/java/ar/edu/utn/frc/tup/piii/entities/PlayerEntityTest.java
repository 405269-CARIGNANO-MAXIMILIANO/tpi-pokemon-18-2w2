package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerEntityTest {

    private PlayerEntity buildDefault() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        return PlayerEntity.builder()
                .id(id)
                .username("ash")
                .passwordHash("hash123")
                .createdAt(now)
                .firstLogin(false)
                .email("ash@pokemon.com")
                .avatarUrl("http://avatar.url")
                .credits(100)
                .elo(1200)
                .updatedAt(now)
                .progress(null)
                .build();
    }

    @Test
    void testNoArgsConstructorAndSetters() {
        PlayerEntity e = new PlayerEntity();
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        e.setId(id);
        e.setUsername("misty");
        e.setPasswordHash("pass");
        e.setCreatedAt(now);
        e.setFirstLogin(true);
        e.setEmail("misty@pokemon.com");
        e.setAvatarUrl(null);
        e.setCredits(50);
        e.setElo(1000);
        e.setUpdatedAt(now);
        e.setProgress(null);

        assertEquals(id, e.getId());
        assertEquals("misty", e.getUsername());
        assertTrue(e.isFirstLogin());
        assertEquals(50, e.getCredits());
    }

    @Test
    void testAllArgsConstructor() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        PlayerEntity e = new PlayerEntity(id, "brock", "hash", now, false, "brock@pokemon.com",
                "http://avatar", 200, 1500, now, null);
        assertEquals(id, e.getId());
        assertEquals("brock", e.getUsername());
        assertEquals(1500, e.getElo());
    }

    @Test
    void testBuilder() {
        PlayerEntity e = buildDefault();
        assertNotNull(e);
        assertEquals("ash", e.getUsername());
        assertEquals(1200, e.getElo());
    }

    @Test
    void testToString() {
        PlayerEntity e = buildDefault();
        String s = e.toString();
        assertNotNull(s);
        assertTrue(s.contains("PlayerEntity"));
    }

    @Test
    void testHashCode() {
        PlayerEntity e1 = buildDefault();
        assertNotNull(e1.hashCode());
        PlayerEntity e2 = new PlayerEntity();
        assertNotNull(e2.hashCode());
    }

    @Test
    void testEqualsReflexive() {
        PlayerEntity e = buildDefault();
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
        LocalDateTime now = LocalDateTime.now();
        PlayerEntity e1 = new PlayerEntity(id, "ash", "hash", now, false, "ash@p.com", null, 0, 0, now, null);
        PlayerEntity e2 = new PlayerEntity(id, "ash", "hash", now, false, "ash@p.com", null, 0, 0, now, null);
        assertEquals(e1, e2);
        assertEquals(e1.hashCode(), e2.hashCode());
    }

    @Test
    void testEqualsDifferentFields() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        PlayerEntity base = new PlayerEntity(id, "ash", "hash", now, false, "ash@p.com", null, 0, 0, now, null);

        assertNotEquals(base, new PlayerEntity(UUID.randomUUID(), "ash", "hash", now, false, "ash@p.com", null, 0, 0, now, null));
        assertNotEquals(base, new PlayerEntity(id, "brock", "hash", now, false, "ash@p.com", null, 0, 0, now, null));
        assertNotEquals(base, new PlayerEntity(id, "ash", "other", now, false, "ash@p.com", null, 0, 0, now, null));
        assertNotEquals(base, new PlayerEntity(id, "ash", "hash", now.plusDays(1), false, "ash@p.com", null, 0, 0, now, null));
        assertNotEquals(base, new PlayerEntity(id, "ash", "hash", now, true, "ash@p.com", null, 0, 0, now, null));
        assertNotEquals(base, new PlayerEntity(id, "ash", "hash", now, false, "other@p.com", null, 0, 0, now, null));
        assertNotEquals(base, new PlayerEntity(id, "ash", "hash", now, false, "ash@p.com", "url", 0, 0, now, null));
        assertNotEquals(base, new PlayerEntity(id, "ash", "hash", now, false, "ash@p.com", null, 99, 0, now, null));
        assertNotEquals(base, new PlayerEntity(id, "ash", "hash", now, false, "ash@p.com", null, 0, 99, now, null));
        assertNotEquals(base, new PlayerEntity(id, "ash", "hash", now, false, "ash@p.com", null, 0, 0, now.plusDays(1), null));
    }

    @Test
    void testEqualsNullFields() {
        PlayerEntity e1 = new PlayerEntity();
        PlayerEntity e2 = new PlayerEntity();
        assertEquals(e1, e2);
    }

    @Test
    void testEqualsOneNullId() {
        PlayerEntity e1 = new PlayerEntity();
        e1.setId(UUID.randomUUID());
        PlayerEntity e2 = new PlayerEntity();
        assertNotEquals(e1, e2);
    }

    @Test
    void testOnCreate() {
        PlayerEntity e = new PlayerEntity();
        assertDoesNotThrow(() -> {
            java.lang.reflect.Method m = PlayerEntity.class.getDeclaredMethod("onCreate");
            m.setAccessible(true);
            m.invoke(e);
        });
        assertNotNull(e.getCreatedAt());
    }

    @Test
    void testOnUpdate() {
        PlayerEntity e = new PlayerEntity();
        assertDoesNotThrow(() -> {
            java.lang.reflect.Method m = PlayerEntity.class.getDeclaredMethod("onUpdate");
            m.setAccessible(true);
            m.invoke(e);
        });
        assertNotNull(e.getUpdatedAt());
    }
}
