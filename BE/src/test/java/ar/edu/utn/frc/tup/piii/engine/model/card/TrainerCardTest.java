package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.enums.SuperTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TrainerCardTest {

    private TrainerCard buildItem() {
        return new TrainerCard("t1", "Potion", List.of(), false,
                TrainerTypeEnum.ITEM, "Heal 30 damage", false);
    }

    @Test
    void constructor_validArgs_setsFields() {
        TrainerCard card = buildItem();
        assertThat(card.getId()).isEqualTo("t1");
        assertThat(card.getName()).isEqualTo("Potion");
        assertThat(card.getSuperType()).isEqualTo(SuperTypeEnum.TRAINER);
        assertThat(card.getTrainerType()).isEqualTo(TrainerTypeEnum.ITEM);
        assertThat(card.getEffect()).isEqualTo("Heal 30 damage");
        assertThat(card.isSupportsMultiple()).isFalse();
    }

    @Test
    void constructor_nullTrainerType_throws() {
        assertThatThrownBy(() ->
                new TrainerCard("t1", "Card", List.of(), false, null, "effect", false))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void constructor_nullEffect_throws() {
        assertThatThrownBy(() ->
                new TrainerCard("t1", "Card", List.of(), false, TrainerTypeEnum.ITEM, null, false))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void constructor_blankEffect_throws() {
        assertThatThrownBy(() ->
                new TrainerCard("t1", "Card", List.of(), false, TrainerTypeEnum.ITEM, "   ", false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("effect must not be blank");
    }

    @Test
    void supportsMultiple_true_isSet() {
        TrainerCard card = new TrainerCard("t2", "Stadium", List.of(), false,
                TrainerTypeEnum.STADIUM, "Stadium effect", true);
        assertThat(card.isSupportsMultiple()).isTrue();
        assertThat(card.getTrainerType()).isEqualTo(TrainerTypeEnum.STADIUM);
    }

    @Test
    void tool_trainerType_isSet() {
        TrainerCard tool = new TrainerCard("t3", "Choice Band", List.of(), false,
                TrainerTypeEnum.TOOL, "Boost damage by 30", false);
        assertThat(tool.getTrainerType()).isEqualTo(TrainerTypeEnum.TOOL);
    }
}
