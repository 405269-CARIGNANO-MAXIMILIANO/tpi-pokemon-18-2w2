package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MissionTemplateEntityTest {

    @Test
    void builder_setsAllFields() {
        UUID id = UUID.randomUUID();

        MissionTemplateEntity entity = MissionTemplateEntity.builder()
                .id(id)
                .name("Win 3 battles")
                .description("Win 3 solo battles")
                .category(MissionCategoryEnum.DAILY)
                .actionType(MissionActionTypeEnum.WIN_GAME)
                .targetValue(3)
                .creditsReward(100)
                .expReward(50)
                .isActive(true)
                .build();

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getName()).isEqualTo("Win 3 battles");
        assertThat(entity.getDescription()).isEqualTo("Win 3 solo battles");
        assertThat(entity.getCategory()).isEqualTo(MissionCategoryEnum.DAILY);
        assertThat(entity.getActionType()).isEqualTo(MissionActionTypeEnum.WIN_GAME);
        assertThat(entity.getTargetValue()).isEqualTo(3);
        assertThat(entity.getCreditsReward()).isEqualTo(100);
        assertThat(entity.getExpReward()).isEqualTo(50);
        assertThat(entity.isActive()).isTrue();
    }

    @Test
    void noArgsConstructor_defaultActive() {
        MissionTemplateEntity entity = new MissionTemplateEntity();
        assertThat(entity.isActive()).isTrue();
    }

    @Test
    void settersWork() {
        MissionTemplateEntity entity = new MissionTemplateEntity();
        UUID id = UUID.randomUUID();
        entity.setId(id);
        entity.setName("Collect cards");
        entity.setDescription("Collect 5 cards");
        entity.setCategory(MissionCategoryEnum.WEEKLY);
        entity.setActionType(MissionActionTypeEnum.COLLECT_CARDS_FROM_PACKS);
        entity.setTargetValue(5);
        entity.setCreditsReward(200);
        entity.setExpReward(75);
        entity.setActive(false);

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getName()).isEqualTo("Collect cards");
        assertThat(entity.getCategory()).isEqualTo(MissionCategoryEnum.WEEKLY);
        assertThat(entity.getActionType()).isEqualTo(MissionActionTypeEnum.COLLECT_CARDS_FROM_PACKS);
        assertThat(entity.getTargetValue()).isEqualTo(5);
        assertThat(entity.getCreditsReward()).isEqualTo(200);
        assertThat(entity.getExpReward()).isEqualTo(75);
        assertThat(entity.isActive()).isFalse();
    }

    @Test
    void allArgsConstructor_works() {
        UUID id = UUID.randomUUID();
        MissionTemplateEntity entity = new MissionTemplateEntity(
                id, "name", "desc", MissionCategoryEnum.DAILY,
                MissionActionTypeEnum.WIN_GAME, 1, 10, 5, false);

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.isActive()).isFalse();
    }
}
