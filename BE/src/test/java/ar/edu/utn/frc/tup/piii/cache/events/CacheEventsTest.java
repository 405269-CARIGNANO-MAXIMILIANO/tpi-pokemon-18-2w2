package ar.edu.utn.frc.tup.piii.cache.events;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CacheEventsTest {

    private static final Object SOURCE = new Object();
    private static final String CARD_ID = "xy1-1";

    // ── CacheHitEvent ─────────────────────────────────────────────────────────

    @Test
    void cacheHitEvent_constructor_setsSourceAndCardId() {
        CacheHitEvent event = new CacheHitEvent(SOURCE, CARD_ID);
        assertThat(event.getCardId()).isEqualTo(CARD_ID);
        assertThat(event.getSource()).isSameAs(SOURCE);
    }

    @Test
    void cacheHitEvent_getCardId_returnsCorrectValue() {
        CacheHitEvent event = new CacheHitEvent(SOURCE, "another-card");
        assertThat(event.getCardId()).isEqualTo("another-card");
    }

    @Test
    void cacheHitEvent_differentCardIds_areDistinct() {
        CacheHitEvent e1 = new CacheHitEvent(SOURCE, "card-1");
        CacheHitEvent e2 = new CacheHitEvent(SOURCE, "card-2");
        assertThat(e1.getCardId()).isNotEqualTo(e2.getCardId());
    }

    // ── CacheMissEvent ────────────────────────────────────────────────────────

    @Test
    void cacheMissEvent_constructor_setsSourceAndCardId() {
        CacheMissEvent event = new CacheMissEvent(SOURCE, CARD_ID);
        assertThat(event.getCardId()).isEqualTo(CARD_ID);
        assertThat(event.getSource()).isSameAs(SOURCE);
    }

    @Test
    void cacheMissEvent_getCardId_returnsCorrectValue() {
        CacheMissEvent event = new CacheMissEvent(SOURCE, "missing-card");
        assertThat(event.getCardId()).isEqualTo("missing-card");
    }

    @Test
    void cacheMissEvent_differentCardIds_areDistinct() {
        CacheMissEvent e1 = new CacheMissEvent(SOURCE, "card-1");
        CacheMissEvent e2 = new CacheMissEvent(SOURCE, "card-2");
        assertThat(e1.getCardId()).isNotEqualTo(e2.getCardId());
    }
}
