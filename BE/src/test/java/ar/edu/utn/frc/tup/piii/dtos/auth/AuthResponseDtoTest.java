package ar.edu.utn.frc.tup.piii.dtos.auth;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AuthResponseDtoTest {

    private AuthResponseDto buildDefault() {
        return AuthResponseDto.builder()
                .id(UUID.randomUUID())
                .token("tok123")
                .username("ash")
                .email("ash@pokemon.com")
                .avatarUrl("http://avatar")
                .firstLogin(false)
                .elo(1200)
                .rankName("Gold")
                .credits(100)
                .build();
    }

    @Test
    void testNoArgsConstructorAndSetters() {
        AuthResponseDto dto = new AuthResponseDto();
        UUID id = UUID.randomUUID();
        dto.setId(id);
        dto.setToken("tok");
        dto.setUsername("misty");
        dto.setEmail("misty@p.com");
        dto.setAvatarUrl(null);
        dto.setFirstLogin(true);
        dto.setElo(1000);
        dto.setRankName("Silver");
        dto.setCredits(50);

        assertEquals(id, dto.getId());
        assertEquals("misty", dto.getUsername());
        assertTrue(dto.isFirstLogin());
        assertEquals(1000, dto.getElo());
    }

    @Test
    void testAllArgsConstructor() {
        UUID id = UUID.randomUUID();
        AuthResponseDto dto = new AuthResponseDto(id, "tok", "ash", "ash@p.com", null, false, 1500, "Platinum", 200);
        assertEquals(id, dto.getId());
        assertEquals("Platinum", dto.getRankName());
        assertEquals(200, dto.getCredits());
    }

    @Test
    void testBuilder() {
        AuthResponseDto dto = buildDefault();
        assertNotNull(dto);
        assertEquals("ash", dto.getUsername());
        assertEquals(1200, dto.getElo());
    }

    @Test
    void testToString() {
        String s = buildDefault().toString();
        assertNotNull(s);
        assertTrue(s.contains("AuthResponseDto"));
    }

    @Test
    void testHashCode() {
        assertNotNull(buildDefault().hashCode());
        assertNotNull(new AuthResponseDto().hashCode());
    }

    @Test
    void testEqualsReflexive() {
        AuthResponseDto dto = buildDefault();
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
        UUID id = UUID.randomUUID();
        AuthResponseDto d1 = new AuthResponseDto(id, "tok", "ash", "ash@p.com", null, false, 1200, "Gold", 100);
        AuthResponseDto d2 = new AuthResponseDto(id, "tok", "ash", "ash@p.com", null, false, 1200, "Gold", 100);
        assertEquals(d1, d2);
        assertEquals(d1.hashCode(), d2.hashCode());
    }

    @Test
    void testEqualsDifferentFields() {
        UUID id = UUID.randomUUID();
        AuthResponseDto base = new AuthResponseDto(id, "tok", "ash", "ash@p.com", null, false, 1200, "Gold", 100);

        assertNotEquals(base, new AuthResponseDto(UUID.randomUUID(), "tok", "ash", "ash@p.com", null, false, 1200, "Gold", 100));
        assertNotEquals(base, new AuthResponseDto(id, "other", "ash", "ash@p.com", null, false, 1200, "Gold", 100));
        assertNotEquals(base, new AuthResponseDto(id, "tok", "brock", "ash@p.com", null, false, 1200, "Gold", 100));
        assertNotEquals(base, new AuthResponseDto(id, "tok", "ash", "other@p.com", null, false, 1200, "Gold", 100));
        assertNotEquals(base, new AuthResponseDto(id, "tok", "ash", "ash@p.com", "url", false, 1200, "Gold", 100));
        assertNotEquals(base, new AuthResponseDto(id, "tok", "ash", "ash@p.com", null, true, 1200, "Gold", 100));
        assertNotEquals(base, new AuthResponseDto(id, "tok", "ash", "ash@p.com", null, false, 9999, "Gold", 100));
        assertNotEquals(base, new AuthResponseDto(id, "tok", "ash", "ash@p.com", null, false, 1200, "Silver", 100));
        assertNotEquals(base, new AuthResponseDto(id, "tok", "ash", "ash@p.com", null, false, 1200, "Gold", 999));
    }

    @Test
    void testEqualsNullFields() {
        assertEquals(new AuthResponseDto(), new AuthResponseDto());
    }
}
