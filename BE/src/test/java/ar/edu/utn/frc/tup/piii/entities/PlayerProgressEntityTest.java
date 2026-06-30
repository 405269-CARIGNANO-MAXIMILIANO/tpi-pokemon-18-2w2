package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerProgressEntityTest {

    @Test
    void builder_setsAllFields() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        PlayerProgressEntity entity = PlayerProgressEntity.builder()
                .playerId(id)
                .level(5)
                .experience(250)
                .experienceToNext(500)
                .soloModeUnlocked(true)
                .versusModeUnlocked(true)
                .tradeUnlocked(false)
                .updatedAt(now)
                .build();

        assertThat(entity.getPlayerId()).isEqualTo(id);
        assertThat(entity.getLevel()).isEqualTo(5);
        assertThat(entity.getExperience()).isEqualTo(250);
        assertThat(entity.getExperienceToNext()).isEqualTo(500);
        assertThat(entity.isSoloModeUnlocked()).isTrue();
        assertThat(entity.isVersusModeUnlocked()).isTrue();
        assertThat(entity.isTradeUnlocked()).isFalse();
        assertThat(entity.getUpdatedAt()).isEqualTo(now);
    }

    @Test
    void noArgsConstructor_defaultValues() {
        PlayerProgressEntity entity = new PlayerProgressEntity();
        assertThat(entity.getLevel()).isEqualTo(1);
        assertThat(entity.getExperience()).isEqualTo(0);
        assertThat(entity.getExperienceToNext()).isEqualTo(100);
        assertThat(entity.isSoloModeUnlocked()).isFalse();
        assertThat(entity.isVersusModeUnlocked()).isFalse();
        assertThat(entity.isTradeUnlocked()).isFalse();
    }

    @Test
    void settersWork() {
        PlayerProgressEntity entity = new PlayerProgressEntity();
        UUID id = UUID.randomUUID();
        entity.setPlayerId(id);
        entity.setLevel(3);
        entity.setExperience(150);
        entity.setExperienceToNext(300);
        entity.setSoloModeUnlocked(true);
        entity.setVersusModeUnlocked(false);
        entity.setTradeUnlocked(true);

        assertThat(entity.getPlayerId()).isEqualTo(id);
        assertThat(entity.getLevel()).isEqualTo(3);
        assertThat(entity.getExperience()).isEqualTo(150);
        assertThat(entity.getExperienceToNext()).isEqualTo(300);
        assertThat(entity.isSoloModeUnlocked()).isTrue();
        assertThat(entity.isVersusModeUnlocked()).isFalse();
        assertThat(entity.isTradeUnlocked()).isTrue();
    }

    @Test
    void onUpdate_setsUpdatedAt() {
        PlayerProgressEntity entity = new PlayerProgressEntity();
        assertThat(entity.getUpdatedAt()).isNull();
        entity.onUpdate();
        assertThat(entity.getUpdatedAt()).isNotNull();
        assertThat(entity.getUpdatedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    void allArgsConstructor_works() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        PlayerEntity player = new PlayerEntity();

        PlayerProgressEntity entity = new PlayerProgressEntity(
                id, player, 2, 50, 200, true, false, true, now);

        assertThat(entity.getPlayerId()).isEqualTo(id);
        assertThat(entity.getPlayer()).isEqualTo(player);
        assertThat(entity.getLevel()).isEqualTo(2);
        assertThat(entity.getExperience()).isEqualTo(50);
        assertThat(entity.getExperienceToNext()).isEqualTo(200);
        assertThat(entity.isSoloModeUnlocked()).isTrue();
        assertThat(entity.isVersusModeUnlocked()).isFalse();
        assertThat(entity.isTradeUnlocked()).isTrue();
        assertThat(entity.getUpdatedAt()).isEqualTo(now);
    }
}
