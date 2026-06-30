package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.PackStatus;
import ar.edu.utn.frc.tup.piii.enums.PackType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PackEntityTest {

    @Test
    void builder_setsAllFields() {
        UUID id = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        PackEntity entity = PackEntity.builder()
                .id(id)
                .playerId(playerId)
                .packType(PackType.BASIC)
                .status(PackStatus.PENDING)
                .cardsObtained("[\"xy1-1\"]")
                .openedAt(now)
                .build();

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getPlayerId()).isEqualTo(playerId);
        assertThat(entity.getPackType()).isEqualTo(PackType.BASIC);
        assertThat(entity.getStatus()).isEqualTo(PackStatus.PENDING);
        assertThat(entity.getCardsObtained()).isEqualTo("[\"xy1-1\"]");
        assertThat(entity.getOpenedAt()).isEqualTo(now);
    }

    @Test
    void noArgsConstructor_works() {
        PackEntity entity = new PackEntity();
        assertThat(entity.getId()).isNull();
        assertThat(entity.getStatus()).isNull();
    }

    @Test
    void settersWork() {
        PackEntity entity = new PackEntity();
        UUID id = UUID.randomUUID();
        entity.setId(id);
        entity.setPackType(PackType.WELCOME);
        entity.setStatus(PackStatus.OPENED);
        entity.setCardsObtained("[\"sm1-5\"]");

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getPackType()).isEqualTo(PackType.WELCOME);
        assertThat(entity.getStatus()).isEqualTo(PackStatus.OPENED);
        assertThat(entity.getCardsObtained()).isEqualTo("[\"sm1-5\"]");
    }

    @Test
    void onCreate_setsOpenedAt_whenNull() {
        PackEntity entity = new PackEntity();
        assertThat(entity.getOpenedAt()).isNull();
        entity.onCreate();
        assertThat(entity.getOpenedAt()).isNotNull();
        assertThat(entity.getOpenedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    void onCreate_setsStatus_whenNull() {
        PackEntity entity = new PackEntity();
        entity.onCreate();
        assertThat(entity.getStatus()).isEqualTo(PackStatus.PENDING);
    }

    @Test
    void onCreate_doesNotOverwrite_openedAt_whenSet() {
        LocalDateTime fixed = LocalDateTime.of(2024, 3, 15, 10, 0);
        PackEntity entity = new PackEntity();
        entity.setOpenedAt(fixed);
        entity.onCreate();
        assertThat(entity.getOpenedAt()).isEqualTo(fixed);
    }

    @Test
    void onCreate_doesNotOverwrite_status_whenSet() {
        PackEntity entity = new PackEntity();
        entity.setStatus(PackStatus.OPENED);
        entity.onCreate();
        assertThat(entity.getStatus()).isEqualTo(PackStatus.OPENED);
    }
}
