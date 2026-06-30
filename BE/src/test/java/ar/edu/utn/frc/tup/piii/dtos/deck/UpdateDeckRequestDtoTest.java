package ar.edu.utn.frc.tup.piii.dtos.deck;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UpdateDeckRequestDto")
class UpdateDeckRequestDtoTest {

    @Test
    @DisplayName("no-args constructor + setters")
    void noArgsAndSetters() {
        UpdateDeckRequestDto dto = new UpdateDeckRequestDto();
        dto.setName("Updated Deck");
        dto.setCardIds(List.of("xy1-5"));
        assertThat(dto.getName()).isEqualTo("Updated Deck");
        assertThat(dto.getCardIds()).containsExactly("xy1-5");
    }

    @Test
    @DisplayName("all-args constructor")
    void allArgsConstructor() {
        List<String> ids = List.of("xy1-1");
        UpdateDeckRequestDto dto = new UpdateDeckRequestDto("Deck", ids);
        assertThat(dto.getName()).isEqualTo("Deck");
        assertThat(dto.getCardIds()).isEqualTo(ids);
    }

    @Test
    @DisplayName("builder")
    void builder() {
        UpdateDeckRequestDto dto = UpdateDeckRequestDto.builder()
                .name("Built")
                .cardIds(List.of("xy1-7"))
                .build();
        assertThat(dto.getName()).isEqualTo("Built");
        assertThat(dto.getCardIds()).containsExactly("xy1-7");
    }

    @Test
    @DisplayName("equals: reflexive")
    void equalsReflexive() {
        UpdateDeckRequestDto dto = new UpdateDeckRequestDto("D", List.of());
        assertThat(dto).isEqualTo(dto);
    }

    @Test
    @DisplayName("equals: null")
    void equalsNull() {
        assertThat(new UpdateDeckRequestDto("D", List.of())).isNotEqualTo(null);
    }

    @Test
    @DisplayName("equals: different type")
    void equalsDifferentType() {
        assertThat(new UpdateDeckRequestDto("D", List.of())).isNotEqualTo(99);
    }

    @Test
    @DisplayName("equals: equal objects")
    void equalsEqual() {
        assertThat(new UpdateDeckRequestDto("D", List.of("xy1-1")))
                .isEqualTo(new UpdateDeckRequestDto("D", List.of("xy1-1")));
    }

    @Test
    @DisplayName("equals: different name")
    void equalsDifferentName() {
        assertThat(new UpdateDeckRequestDto("D1", List.of()))
                .isNotEqualTo(new UpdateDeckRequestDto("D2", List.of()));
    }

    @Test
    @DisplayName("equals: different cardIds")
    void equalsDifferentCardIds() {
        assertThat(new UpdateDeckRequestDto("D", List.of("xy1-1")))
                .isNotEqualTo(new UpdateDeckRequestDto("D", List.of("xy1-2")));
    }

    @Test
    @DisplayName("equals: null name handled")
    void equalsNullName() {
        UpdateDeckRequestDto a = new UpdateDeckRequestDto(null, List.of());
        UpdateDeckRequestDto b = new UpdateDeckRequestDto(null, List.of());
        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(new UpdateDeckRequestDto("D", List.of()));
    }

    @Test
    @DisplayName("equals: null cardIds handled")
    void equalsNullCardIds() {
        UpdateDeckRequestDto a = new UpdateDeckRequestDto("D", null);
        UpdateDeckRequestDto b = new UpdateDeckRequestDto("D", null);
        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(new UpdateDeckRequestDto("D", List.of()));
    }

    @Test
    @DisplayName("hashCode: consistent")
    void hashCodeConsistent() {
        assertThat(new UpdateDeckRequestDto("D", List.of("xy1-1")).hashCode())
                .isEqualTo(new UpdateDeckRequestDto("D", List.of("xy1-1")).hashCode());
    }

    @Test
    @DisplayName("toString: contains field values")
    void toStringContainsFields() {
        String str = new UpdateDeckRequestDto("MyDeck", List.of("xy1-1")).toString();
        assertThat(str).contains("MyDeck").contains("xy1-1");
    }
}
