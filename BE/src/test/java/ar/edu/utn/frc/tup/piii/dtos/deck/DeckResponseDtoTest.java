package ar.edu.utn.frc.tup.piii.dtos.deck;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DeckResponseDtoTest {

    private DeckResponseDto buildDefault() {
        UUID id = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<String> cards = List.of("card1", "card2");
        List<ValidationIssue> issues = List.of();
        return DeckResponseDto.builder()
                .id(id)
                .playerId(playerId)
                .name("Fire Deck")
                .cardIds(cards)
                .cardCount(60)
                .energyTypeCount(2)
                .valid(true)
                .issues(issues)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    @Test
    void testNoArgsConstructorAndSetters() {
        DeckResponseDto dto = new DeckResponseDto();
        UUID id = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        dto.setId(id);
        dto.setPlayerId(playerId);
        dto.setName("Water Deck");
        dto.setCardIds(List.of("a", "b"));
        dto.setCardCount(2);
        dto.setEnergyTypeCount(1);
        dto.setValid(false);
        dto.setIssues(null);
        dto.setCreatedAt(now);
        dto.setUpdatedAt(now);

        assertEquals(id, dto.getId());
        assertEquals("Water Deck", dto.getName());
        assertFalse(dto.isValid());
    }

    @Test
    void testAllArgsConstructor() {
        UUID id = UUID.randomUUID();
        UUID pid = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        DeckResponseDto dto = new DeckResponseDto(id, pid, "Deck", List.of("c1"), 1, 1, true, null, now, now);
        assertEquals(id, dto.getId());
        assertEquals("Deck", dto.getName());
    }

    @Test
    void testBuilder() {
        DeckResponseDto dto = buildDefault();
        assertNotNull(dto);
        assertEquals("Fire Deck", dto.getName());
        assertEquals(60, dto.getCardCount());
    }

    @Test
    void testToString() {
        String s = buildDefault().toString();
        assertNotNull(s);
        assertTrue(s.contains("DeckResponseDto"));
    }

    @Test
    void testHashCode() {
        assertNotNull(buildDefault().hashCode());
        assertNotNull(new DeckResponseDto().hashCode());
    }

    @Test
    void testEqualsReflexive() {
        DeckResponseDto dto = buildDefault();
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
        UUID pid = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<String> cards = List.of("c1");
        DeckResponseDto d1 = new DeckResponseDto(id, pid, "D", cards, 1, 1, true, null, now, now);
        DeckResponseDto d2 = new DeckResponseDto(id, pid, "D", cards, 1, 1, true, null, now, now);
        assertEquals(d1, d2);
        assertEquals(d1.hashCode(), d2.hashCode());
    }

    @Test
    void testEqualsDifferentFields() {
        UUID id = UUID.randomUUID();
        UUID pid = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<String> cards = List.of("c1");
        DeckResponseDto base = new DeckResponseDto(id, pid, "D", cards, 1, 1, true, null, now, now);

        assertNotEquals(base, new DeckResponseDto(UUID.randomUUID(), pid, "D", cards, 1, 1, true, null, now, now));
        assertNotEquals(base, new DeckResponseDto(id, UUID.randomUUID(), "D", cards, 1, 1, true, null, now, now));
        assertNotEquals(base, new DeckResponseDto(id, pid, "Other", cards, 1, 1, true, null, now, now));
        assertNotEquals(base, new DeckResponseDto(id, pid, "D", List.of("c2"), 1, 1, true, null, now, now));
        assertNotEquals(base, new DeckResponseDto(id, pid, "D", cards, 99, 1, true, null, now, now));
        assertNotEquals(base, new DeckResponseDto(id, pid, "D", cards, 1, 99, true, null, now, now));
        assertNotEquals(base, new DeckResponseDto(id, pid, "D", cards, 1, 1, false, null, now, now));
        assertNotEquals(base, new DeckResponseDto(id, pid, "D", cards, 1, 1, true,
                List.of(new ValidationIssue("CODE", "msg")), now, now));
        assertNotEquals(base, new DeckResponseDto(id, pid, "D", cards, 1, 1, true, null, now.plusDays(1), now));
        assertNotEquals(base, new DeckResponseDto(id, pid, "D", cards, 1, 1, true, null, now, now.plusDays(1)));
    }

    @Test
    void testEqualsNullFields() {
        assertEquals(new DeckResponseDto(), new DeckResponseDto());
    }
}
