package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FreePackCooldownEntityTest {

    @Test
    void builder_setsAllFields() {
        UUID playerId = UUID.randomUUID();
        LocalDateTime last = LocalDateTime.of(2024, 6, 1, 10, 0);
        LocalDateTime next = LocalDateTime.of(2024, 6, 2, 10, 0);

        FreePackCooldownEntity entity = FreePackCooldownEntity.builder()
                .playerId(playerId)
                .lastFreePackAt(last)
                .nextFreePackAt(next)
                .build();

        assertThat(entity.getPlayerId()).isEqualTo(playerId);
        assertThat(entity.getLastFreePackAt()).isEqualTo(last);
        assertThat(entity.getNextFreePackAt()).isEqualTo(next);
    }

    @Test
    void noArgsConstructor_works() {
        FreePackCooldownEntity entity = new FreePackCooldownEntity();
        assertThat(entity.getPlayerId()).isNull();
        assertThat(entity.getLastFreePackAt()).isNull();
        assertThat(entity.getNextFreePackAt()).isNull();
    }

    @Test
    void settersWork() {
        FreePackCooldownEntity entity = new FreePackCooldownEntity();
        UUID playerId = UUID.randomUUID();
        LocalDateTime last = LocalDateTime.now();
        LocalDateTime next = last.plusDays(1);

        entity.setPlayerId(playerId);
        entity.setLastFreePackAt(last);
        entity.setNextFreePackAt(next);

        assertThat(entity.getPlayerId()).isEqualTo(playerId);
        assertThat(entity.getLastFreePackAt()).isEqualTo(last);
        assertThat(entity.getNextFreePackAt()).isEqualTo(next);
    }

    @Test
    void allArgsConstructor_works() {
        UUID playerId = UUID.randomUUID();
        LocalDateTime last = LocalDateTime.now();
        LocalDateTime next = last.plusHours(24);
        FreePackCooldownEntity entity = new FreePackCooldownEntity(playerId, last, next);

        assertThat(entity.getPlayerId()).isEqualTo(playerId);
        assertThat(entity.getLastFreePackAt()).isEqualTo(last);
        assertThat(entity.getNextFreePackAt()).isEqualTo(next);
    }
}
