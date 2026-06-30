package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.MissionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MissionsEntityTest {

    @Test
    void builder_setsAllFields() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        MissionsEntity entity = MissionsEntity.builder()
                .id(id)
                .missionType(MissionType.WIN_BATTLE)
                .description("Win 5 battles")
                .targetValue(5)
                .currentValue(2)
                .completed(false)
                .xpReward(100)
                .creditsReward(50)
                .createdAt(now)
                .build();

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getMissionType()).isEqualTo(MissionType.WIN_BATTLE);
        assertThat(entity.getDescription()).isEqualTo("Win 5 battles");
        assertThat(entity.getTargetValue()).isEqualTo(5);
        assertThat(entity.getCurrentValue()).isEqualTo(2);
        assertThat(entity.isCompleted()).isFalse();
        assertThat(entity.getXpReward()).isEqualTo(100);
        assertThat(entity.getCreditsReward()).isEqualTo(50);
        assertThat(entity.getCreatedAt()).isEqualTo(now);
    }

    @Test
    void noArgsConstructor_defaultValues() {
        MissionsEntity entity = new MissionsEntity();
        assertThat(entity.getCurrentValue()).isEqualTo(0);
        assertThat(entity.isCompleted()).isFalse();
        assertThat(entity.getCreditsReward()).isEqualTo(0);
    }

    @Test
    void settersWork() {
        MissionsEntity entity = new MissionsEntity();
        UUID id = UUID.randomUUID();
        entity.setId(id);
        entity.setDescription("New desc");
        entity.setTargetValue(10);
        entity.setCurrentValue(3);
        entity.setCompleted(true);
        entity.setXpReward(200);
        entity.setCreditsReward(75);
        LocalDateTime now = LocalDateTime.now();
        entity.setCompletedAt(now);

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getDescription()).isEqualTo("New desc");
        assertThat(entity.getTargetValue()).isEqualTo(10);
        assertThat(entity.getCurrentValue()).isEqualTo(3);
        assertThat(entity.isCompleted()).isTrue();
        assertThat(entity.getXpReward()).isEqualTo(200);
        assertThat(entity.getCreditsReward()).isEqualTo(75);
        assertThat(entity.getCompletedAt()).isEqualTo(now);
    }

    @Test
    void onCreate_setsCreatedAt() {
        MissionsEntity entity = new MissionsEntity();
        assertThat(entity.getCreatedAt()).isNull();
        entity.onCreate();
        assertThat(entity.getCreatedAt()).isNotNull();
        assertThat(entity.getCreatedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }
}
