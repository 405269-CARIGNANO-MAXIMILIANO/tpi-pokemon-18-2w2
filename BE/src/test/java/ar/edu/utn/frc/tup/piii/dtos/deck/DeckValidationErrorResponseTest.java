package ar.edu.utn.frc.tup.piii.dtos.deck;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DeckValidationErrorResponse")
class DeckValidationErrorResponseTest {

    @Test
    @DisplayName("builder sets all fields")
    void builderSetsAllFields() {
        ValidationIssue issue = ValidationIssue.builder().code("C").message("M").build();
        DeckValidationErrorResponse resp = DeckValidationErrorResponse.builder()
                .timestamp("2024-01-01T00:00:00Z")
                .status(422)
                .error("Unprocessable Entity")
                .message("Deck validation failed")
                .issues(List.of(issue))
                .build();

        assertThat(resp.getTimestamp()).isEqualTo("2024-01-01T00:00:00Z");
        assertThat(resp.getStatus()).isEqualTo(422);
        assertThat(resp.getError()).isEqualTo("Unprocessable Entity");
        assertThat(resp.getMessage()).isEqualTo("Deck validation failed");
        assertThat(resp.getIssues()).hasSize(1);
        assertThat(resp.getIssues().get(0).getCode()).isEqualTo("C");
    }

    @Test
    @DisplayName("equals: reflexive")
    void equalsReflexive() {
        DeckValidationErrorResponse r = DeckValidationErrorResponse.builder().status(422).build();
        assertThat(r).isEqualTo(r);
    }

    @Test
    @DisplayName("equals: null")
    void equalsNull() {
        DeckValidationErrorResponse r = DeckValidationErrorResponse.builder().status(422).build();
        assertThat(r).isNotEqualTo(null);
    }

    @Test
    @DisplayName("equals: different type")
    void equalsDifferentType() {
        DeckValidationErrorResponse r = DeckValidationErrorResponse.builder().status(422).build();
        assertThat(r).isNotEqualTo("string");
    }

    @Test
    @DisplayName("equals: equal objects")
    void equalsEqual() {
        DeckValidationErrorResponse a = DeckValidationErrorResponse.builder()
                .timestamp("t").status(422).error("e").message("m").issues(List.of()).build();
        DeckValidationErrorResponse b = DeckValidationErrorResponse.builder()
                .timestamp("t").status(422).error("e").message("m").issues(List.of()).build();
        assertThat(a).isEqualTo(b);
    }

    @Test
    @DisplayName("equals: different status")
    void equalsDifferentStatus() {
        DeckValidationErrorResponse a = DeckValidationErrorResponse.builder().status(422).build();
        DeckValidationErrorResponse b = DeckValidationErrorResponse.builder().status(400).build();
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("equals: different message")
    void equalsDifferentMessage() {
        DeckValidationErrorResponse a = DeckValidationErrorResponse.builder().message("m1").build();
        DeckValidationErrorResponse b = DeckValidationErrorResponse.builder().message("m2").build();
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("equals: null fields handled")
    void equalsNullFields() {
        DeckValidationErrorResponse a = DeckValidationErrorResponse.builder().build();
        DeckValidationErrorResponse b = DeckValidationErrorResponse.builder().build();
        assertThat(a).isEqualTo(b);
    }

    @Test
    @DisplayName("hashCode: consistent")
    void hashCodeConsistent() {
        DeckValidationErrorResponse a = DeckValidationErrorResponse.builder().status(422).message("m").build();
        DeckValidationErrorResponse b = DeckValidationErrorResponse.builder().status(422).message("m").build();
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("toString: contains fields")
    void toStringContainsFields() {
        DeckValidationErrorResponse r = DeckValidationErrorResponse.builder()
                .status(422).message("Deck validation failed").build();
        String str = r.toString();
        assertThat(str).contains("422").contains("Deck validation failed");
    }
}
