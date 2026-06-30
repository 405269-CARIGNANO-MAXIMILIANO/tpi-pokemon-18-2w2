package ar.edu.utn.frc.tup.piii.dtos.deck;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ValidationIssue")
class ValidationIssueTest {

    @Test
    @DisplayName("no-args constructor + setters")
    void noArgsAndSetters() {
        ValidationIssue issue = new ValidationIssue();
        issue.setCode("INVALID_DECK_SIZE");
        issue.setMessage("Must have 60 cards");
        assertThat(issue.getCode()).isEqualTo("INVALID_DECK_SIZE");
        assertThat(issue.getMessage()).isEqualTo("Must have 60 cards");
    }

    @Test
    @DisplayName("all-args constructor")
    void allArgsConstructor() {
        ValidationIssue issue = new ValidationIssue("CARD_LIMIT_EXCEEDED", "Too many copies");
        assertThat(issue.getCode()).isEqualTo("CARD_LIMIT_EXCEEDED");
        assertThat(issue.getMessage()).isEqualTo("Too many copies");
    }

    @Test
    @DisplayName("builder")
    void builder() {
        ValidationIssue issue = ValidationIssue.builder()
                .code("NO_BASIC_POKEMON")
                .message("Deck needs a basic Pokemon")
                .build();
        assertThat(issue.getCode()).isEqualTo("NO_BASIC_POKEMON");
        assertThat(issue.getMessage()).isEqualTo("Deck needs a basic Pokemon");
    }

    @Test
    @DisplayName("equals: reflexive")
    void equalsReflexive() {
        ValidationIssue issue = new ValidationIssue("C", "M");
        assertThat(issue).isEqualTo(issue);
    }

    @Test
    @DisplayName("equals: null")
    void equalsNull() {
        assertThat(new ValidationIssue("C", "M")).isNotEqualTo(null);
    }

    @Test
    @DisplayName("equals: different type")
    void equalsDifferentType() {
        assertThat(new ValidationIssue("C", "M")).isNotEqualTo("string");
    }

    @Test
    @DisplayName("equals: equal objects")
    void equalsEqual() {
        assertThat(new ValidationIssue("C", "M")).isEqualTo(new ValidationIssue("C", "M"));
    }

    @Test
    @DisplayName("equals: different code")
    void equalsDifferentCode() {
        assertThat(new ValidationIssue("C1", "M")).isNotEqualTo(new ValidationIssue("C2", "M"));
    }

    @Test
    @DisplayName("equals: different message")
    void equalsDifferentMessage() {
        assertThat(new ValidationIssue("C", "M1")).isNotEqualTo(new ValidationIssue("C", "M2"));
    }

    @Test
    @DisplayName("equals: null code handled")
    void equalsNullCode() {
        ValidationIssue a = new ValidationIssue(null, "M");
        ValidationIssue b = new ValidationIssue(null, "M");
        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(new ValidationIssue("C", "M"));
    }

    @Test
    @DisplayName("equals: null message handled")
    void equalsNullMessage() {
        ValidationIssue a = new ValidationIssue("C", null);
        ValidationIssue b = new ValidationIssue("C", null);
        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(new ValidationIssue("C", "M"));
    }

    @Test
    @DisplayName("hashCode: consistent")
    void hashCodeConsistent() {
        assertThat(new ValidationIssue("C", "M").hashCode())
                .isEqualTo(new ValidationIssue("C", "M").hashCode());
    }

    @Test
    @DisplayName("toString: contains fields")
    void toStringContainsFields() {
        String str = new ValidationIssue("MY_CODE", "my message").toString();
        assertThat(str).contains("MY_CODE").contains("my message");
    }
}
