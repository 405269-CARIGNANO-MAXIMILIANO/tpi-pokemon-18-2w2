package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerCollectionEntityTest {

    @Test
    void builder_setsAllFields() {
        UUID id = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        PlayerCollectionEntity entity = PlayerCollectionEntity.builder()
                .id(id)
                .playerId(playerId)
                .cardId("xy1-1")
                .quantity(3)
                .obtainedAt(now)
                .build();

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getPlayerId()).isEqualTo(playerId);
        assertThat(entity.getCardId()).isEqualTo("xy1-1");
        assertThat(entity.getQuantity()).isEqualTo(3);
        assertThat(entity.getObtainedAt()).isEqualTo(now);
    }

    @Test
    void noArgsConstructor_works() {
        PlayerCollectionEntity entity = new PlayerCollectionEntity();
        assertThat(entity.getId()).isNull();
        assertThat(entity.getQuantity()).isEqualTo(0);
    }

    @Test
    void settersWork() {
        PlayerCollectionEntity entity = new PlayerCollectionEntity();
        UUID id = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();

        entity.setId(id);
        entity.setPlayerId(playerId);
        entity.setCardId("sm1-5");
        entity.setQuantity(2);

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getPlayerId()).isEqualTo(playerId);
        assertThat(entity.getCardId()).isEqualTo("sm1-5");
        assertThat(entity.getQuantity()).isEqualTo(2);
    }

    @Test
    void onCreate_setsObtainedAt_whenNull() {
        PlayerCollectionEntity entity = new PlayerCollectionEntity();
        assertThat(entity.getObtainedAt()).isNull();
        entity.onCreate();
        assertThat(entity.getObtainedAt()).isNotNull();
        assertThat(entity.getObtainedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    void onCreate_doesNotOverwrite_whenAlreadySet() {
        LocalDateTime fixed = LocalDateTime.of(2024, 1, 1, 12, 0);
        PlayerCollectionEntity entity = new PlayerCollectionEntity();
        entity.setObtainedAt(fixed);
        entity.onCreate();
        assertThat(entity.getObtainedAt()).isEqualTo(fixed);
    }
}
