package ar.edu.utn.frc.tup.piii.dtos.deck;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CreateDeckRequestDto")
class CreateDeckRequestDtoTest {

    @Test
    @DisplayName("no-args constructor + setters")
    void noArgsAndSetters() {
        CreateDeckRequestDto dto = new CreateDeckRequestDto();
        dto.setName("My Deck");
        dto.setCardIds(List.of("xy1-1", "xy1-2"));
        assertThat(dto.getName()).isEqualTo("My Deck");
        assertThat(dto.getCardIds()).containsExactly("xy1-1", "xy1-2");
    }

    @Test
    @DisplayName("all-args constructor")
    void allArgsConstructor() {
        List<String> ids = List.of("xy1-1");
        CreateDeckRequestDto dto = new CreateDeckRequestDto("Deck", ids);
        assertThat(dto.getName()).isEqualTo("Deck");
        assertThat(dto.getCardIds()).isEqualTo(ids);
    }

    @Test
    @DisplayName("builder")
    void builder() {
        CreateDeckRequestDto dto = CreateDeckRequestDto.builder()
                .name("Built Deck")
                .cardIds(List.of("xy1-3"))
                .build();
        assertThat(dto.getName()).isEqualTo("Built Deck");
        assertThat(dto.getCardIds()).containsExactly("xy1-3");
    }

    @Test
    @DisplayName("equals: reflexive")
    void equalsReflexive() {
        CreateDeckRequestDto dto = new CreateDeckRequestDto("D", List.of("xy1-1"));
        assertThat(dto).isEqualTo(dto);
    }

    @Test
    @DisplayName("equals: null")
    void equalsNull() {
        assertThat(new CreateDeckRequestDto("D", List.of())).isNotEqualTo(null);
    }

    @Test
    @DisplayName("equals: different type")
    void equalsDifferentType() {
        assertThat(new CreateDeckRequestDto("D", List.of())).isNotEqualTo("string");
    }

    @Test
    @DisplayName("equals: equal objects")
    void equalsEqual() {
        List<String> ids = List.of("xy1-1", "xy1-2");
        CreateDeckRequestDto a = new CreateDeckRequestDto("D", ids);
        CreateDeckRequestDto b = new CreateDeckRequestDto("D", ids);
        assertThat(a).isEqualTo(b);
    }

    @Test
    @DisplayName("equals: different name")
    void equalsDifferentName() {
        assertThat(new CreateDeckRequestDto("D1", List.of()))
                .isNotEqualTo(new CreateDeckRequestDto("D2", List.of()));
    }

    @Test
    @DisplayName("equals: different cardIds")
    void equalsDifferentCardIds() {
        assertThat(new CreateDeckRequestDto("D", List.of("xy1-1")))
                .isNotEqualTo(new CreateDeckRequestDto("D", List.of("xy1-2")));
    }

    @Test
    @DisplayName("equals: null name handled")
    void equalsNullName() {
        CreateDeckRequestDto a = new CreateDeckRequestDto(null, List.of());
        CreateDeckRequestDto b = new CreateDeckRequestDto(null, List.of());
        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(new CreateDeckRequestDto("D", List.of()));
    }

    @Test
    @DisplayName("equals: null cardIds handled")
    void equalsNullCardIds() {
        CreateDeckRequestDto a = new CreateDeckRequestDto("D", null);
        CreateDeckRequestDto b = new CreateDeckRequestDto("D", null);
        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(new CreateDeckRequestDto("D", List.of()));
    }

    @Test
    @DisplayName("hashCode: consistent")
    void hashCodeConsistent() {
        CreateDeckRequestDto a = new CreateDeckRequestDto("D", List.of("xy1-1"));
        CreateDeckRequestDto b = new CreateDeckRequestDto("D", List.of("xy1-1"));
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("toString: contains field values")
    void toStringContainsFields() {
        String str = new CreateDeckRequestDto("MyDeck", List.of("xy1-1")).toString();
        assertThat(str).contains("MyDeck").contains("xy1-1");
    }
}
