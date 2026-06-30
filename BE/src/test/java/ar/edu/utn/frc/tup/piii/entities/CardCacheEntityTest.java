package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class CardCacheEntityTest {

    @Test
    void settersAndGetters_work() {
        CardCacheEntity entity = new CardCacheEntity();
        LocalDateTime cached = LocalDateTime.of(2024, 1, 1, 12, 0);
        LocalDateTime expires = cached.plusDays(1);

        entity.setCardId("xy1-1");
        entity.setCardData("{\"name\":\"Bulbasaur\"}");
        entity.setEtag("abc123");
        entity.setCachedAt(cached);
        entity.setExpiresAt(expires);

        assertThat(entity.getCardId()).isEqualTo("xy1-1");
        assertThat(entity.getCardData()).isEqualTo("{\"name\":\"Bulbasaur\"}");
        assertThat(entity.getEtag()).isEqualTo("abc123");
        assertThat(entity.getCachedAt()).isEqualTo(cached);
        assertThat(entity.getExpiresAt()).isEqualTo(expires);
    }

    @Test
    void equalsAndHashCode_byCardId() {
        CardCacheEntity a = new CardCacheEntity();
        a.setCardId("xy1-1");
        a.setCardData("{\"name\":\"A\"}");
        a.setExpiresAt(LocalDateTime.now());

        CardCacheEntity b = new CardCacheEntity();
        b.setCardId("xy1-1");
        b.setCardData("{\"name\":\"A\"}");
        b.setExpiresAt(a.getExpiresAt());

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    void notEquals_differentCardId() {
        CardCacheEntity a = new CardCacheEntity();
        a.setCardId("xy1-1");

        CardCacheEntity b = new CardCacheEntity();
        b.setCardId("xy1-2");

        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void toString_containsCardId() {
        CardCacheEntity entity = new CardCacheEntity();
        entity.setCardId("sm1-5");
        assertThat(entity.toString()).contains("sm1-5");
    }

    @Test
    void noArgsConstructor_allNull() {
        CardCacheEntity entity = new CardCacheEntity();
        assertThat(entity.getCardId()).isNull();
        assertThat(entity.getCardData()).isNull();
        assertThat(entity.getEtag()).isNull();
    }

    @Test
    void equals_differentFields() {
        CardCacheEntity base = new CardCacheEntity();
        base.setCardId("xy1-1");
        base.setCardData("{\"name\":\"Bulbasaur\"}");
        base.setEtag("abc");
        LocalDateTime cached = LocalDateTime.of(2024, 1, 1, 12, 0);
        base.setCachedAt(cached);
        base.setExpiresAt(cached.plusDays(1));

        // same values
        CardCacheEntity equal = new CardCacheEntity();
        equal.setCardId("xy1-1");
        equal.setCardData("{\"name\":\"Bulbasaur\"}");
        equal.setEtag("abc");
        equal.setCachedAt(cached);
        equal.setExpiresAt(cached.plusDays(1));
        assertThat(base).isEqualTo(equal);
        assertThat(base.hashCode()).isEqualTo(equal.hashCode());

        // self
        assertThat(base).isEqualTo(base);
        assertThat(base.hashCode()).isEqualTo(base.hashCode());

        // null and different type
        assertThat(base).isNotEqualTo(null);
        assertThat(base).isNotEqualTo("string");

        // canEqual
        assertThat(base.canEqual(equal)).isTrue();
        assertThat(base.canEqual("string")).isFalse();

        // diff cardId
        CardCacheEntity diffId = new CardCacheEntity();
        diffId.setCardId("xy1-2");
        diffId.setCardData(base.getCardData());
        diffId.setEtag(base.getEtag());
        diffId.setCachedAt(base.getCachedAt());
        diffId.setExpiresAt(base.getExpiresAt());
        assertThat(base).isNotEqualTo(diffId);

        // diff cardData
        CardCacheEntity diffData = new CardCacheEntity();
        diffData.setCardId(base.getCardId());
        diffData.setCardData("{\"name\":\"Ivysaur\"}");
        diffData.setEtag(base.getEtag());
        diffData.setCachedAt(base.getCachedAt());
        diffData.setExpiresAt(base.getExpiresAt());
        assertThat(base).isNotEqualTo(diffData);

        // diff etag
        CardCacheEntity diffEtag = new CardCacheEntity();
        diffEtag.setCardId(base.getCardId());
        diffEtag.setCardData(base.getCardData());
        diffEtag.setEtag("xyz");
        diffEtag.setCachedAt(base.getCachedAt());
        diffEtag.setExpiresAt(base.getExpiresAt());
        assertThat(base).isNotEqualTo(diffEtag);

        // diff cachedAt
        CardCacheEntity diffCachedAt = new CardCacheEntity();
        diffCachedAt.setCardId(base.getCardId());
        diffCachedAt.setCardData(base.getCardData());
        diffCachedAt.setEtag(base.getEtag());
        diffCachedAt.setCachedAt(cached.plusHours(1));
        diffCachedAt.setExpiresAt(base.getExpiresAt());
        assertThat(base).isNotEqualTo(diffCachedAt);

        // diff expiresAt
        CardCacheEntity diffExpiresAt = new CardCacheEntity();
        diffExpiresAt.setCardId(base.getCardId());
        diffExpiresAt.setCardData(base.getCardData());
        diffExpiresAt.setEtag(base.getEtag());
        diffExpiresAt.setCachedAt(base.getCachedAt());
        diffExpiresAt.setExpiresAt(cached.plusDays(2));
        assertThat(base).isNotEqualTo(diffExpiresAt);
    }
}
