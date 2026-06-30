package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.MissionStatusEnum;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerMissionEntityTest {

    @Test
    void builder_setsAllFields() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        PlayerEntity player = new PlayerEntity();
        MissionTemplateEntity template = new MissionTemplateEntity();

        PlayerMissionEntity entity = PlayerMissionEntity.builder()
                .id(id)
                .player(player)
                .template(template)
                .currentProgress(3)
                .status(MissionStatusEnum.COMPLETED)
                .assignedAt(now)
                .cycleStart(now)
                .claimedAt(now)
                .resolvedParam("FIRE")
                .build();

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getPlayer()).isEqualTo(player);
        assertThat(entity.getTemplate()).isEqualTo(template);
        assertThat(entity.getCurrentProgress()).isEqualTo(3);
        assertThat(entity.getStatus()).isEqualTo(MissionStatusEnum.COMPLETED);
        assertThat(entity.getAssignedAt()).isEqualTo(now);
        assertThat(entity.getCycleStart()).isEqualTo(now);
        assertThat(entity.getClaimedAt()).isEqualTo(now);
        assertThat(entity.getResolvedParam()).isEqualTo("FIRE");
    }

    @Test
    void noArgsConstructor_defaultValues() {
        PlayerMissionEntity entity = new PlayerMissionEntity();
        assertThat(entity.getCurrentProgress()).isEqualTo(0);
        assertThat(entity.getStatus()).isEqualTo(MissionStatusEnum.IN_PROGRESS);
    }

    @Test
    void settersWork() {
        PlayerMissionEntity entity = new PlayerMissionEntity();
        UUID id = UUID.randomUUID();
        entity.setId(id);
        entity.setCurrentProgress(5);
        entity.setStatus(MissionStatusEnum.COMPLETED);
        entity.setResolvedParam("WATER");

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getCurrentProgress()).isEqualTo(5);
        assertThat(entity.getStatus()).isEqualTo(MissionStatusEnum.COMPLETED);
        assertThat(entity.getResolvedParam()).isEqualTo("WATER");
    }

    @Test
    void onCreate_setsAssignedAt() {
        PlayerMissionEntity entity = new PlayerMissionEntity();
        assertThat(entity.getAssignedAt()).isNull();
        entity.onCreate();
        assertThat(entity.getAssignedAt()).isNotNull();
        assertThat(entity.getAssignedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }
}
