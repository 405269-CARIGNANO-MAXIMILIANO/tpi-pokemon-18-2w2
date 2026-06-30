package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.MissionBonusStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerMissionBonusEntityTest {

    @Test
    void builder_setsAllFields() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        PlayerEntity player = new PlayerEntity();

        PlayerMissionBonusEntity entity = PlayerMissionBonusEntity.builder()
                .id(id)
                .player(player)
                .category(MissionCategoryEnum.DAILY)
                .cycleStart(now)
                .status(MissionBonusStatusEnum.UNLOCKED)
                .claimedAt(now)
                .build();

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getPlayer()).isEqualTo(player);
        assertThat(entity.getCategory()).isEqualTo(MissionCategoryEnum.DAILY);
        assertThat(entity.getCycleStart()).isEqualTo(now);
        assertThat(entity.getStatus()).isEqualTo(MissionBonusStatusEnum.UNLOCKED);
        assertThat(entity.getClaimedAt()).isEqualTo(now);
    }

    @Test
    void noArgsConstructor_defaultStatus() {
        PlayerMissionBonusEntity entity = new PlayerMissionBonusEntity();
        assertThat(entity.getStatus()).isEqualTo(MissionBonusStatusEnum.LOCKED);
    }

    @Test
    void settersWork() {
        PlayerMissionBonusEntity entity = new PlayerMissionBonusEntity();
        UUID id = UUID.randomUUID();
        entity.setId(id);
        entity.setCategory(MissionCategoryEnum.WEEKLY);
        entity.setStatus(MissionBonusStatusEnum.CLAIMED);
        LocalDateTime now = LocalDateTime.now();
        entity.setClaimedAt(now);

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getCategory()).isEqualTo(MissionCategoryEnum.WEEKLY);
        assertThat(entity.getStatus()).isEqualTo(MissionBonusStatusEnum.CLAIMED);
        assertThat(entity.getClaimedAt()).isEqualTo(now);
    }

    @Test
    void allArgsConstructor_works() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        PlayerEntity player = new PlayerEntity();

        PlayerMissionBonusEntity entity = new PlayerMissionBonusEntity(
                id, player, MissionCategoryEnum.DAILY, now,
                MissionBonusStatusEnum.CLAIMED, now);

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getStatus()).isEqualTo(MissionBonusStatusEnum.CLAIMED);
    }
}
