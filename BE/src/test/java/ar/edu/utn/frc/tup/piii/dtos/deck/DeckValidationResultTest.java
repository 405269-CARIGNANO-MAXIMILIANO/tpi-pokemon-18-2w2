package ar.edu.utn.frc.tup.piii.dtos.deck;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link DeckValidationResult}.
 *
 * <p>Verifies the static factory methods, the {@code valid} flag,
 * the immutability contract of {@code getIssues()}, and edge cases.
 */
@DisplayName("DeckValidationResult")
class DeckValidationResultTest {

    // ── ok() factory ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("ok() should return a valid result with no issues")
    void okShouldReturnValidResultWithNoIssues() {
        // When
        DeckValidationResult result = DeckValidationResult.ok();

        // Then
        assertThat(result.isValid()).isTrue();
        assertThat(result.getIssues()).isEmpty();
    }

    // ── failure() factory ─────────────────────────────────────────────────────

    @Test
    @DisplayName("failure() should return an invalid result containing the provided issues")
    void failureShouldReturnInvalidResultWithIssues() {
        // Given
        ValidationIssue issue = ValidationIssue.builder()
                .code("INVALID_DECK_SIZE")
                .message("The deck must have exactly 60 cards (current: 50)")
                .build();

        // When
        DeckValidationResult result = DeckValidationResult.failure(List.of(issue));

        // Then
        assertThat(result.isValid()).isFalse();
        assertThat(result.getIssues()).hasSize(1);
        assertThat(result.getIssues().get(0).getCode()).isEqualTo("INVALID_DECK_SIZE");
    }

    @Test
    @DisplayName("failure() should return an invalid result even when the issues list is empty")
    void failureShouldReturnInvalidEvenWithEmptyIssueList() {
        // When
        DeckValidationResult result = DeckValidationResult.failure(List.of());

        // Then
        assertThat(result.isValid()).isFalse();
        assertThat(result.getIssues()).isEmpty();
    }

    @Test
    @DisplayName("failure() should preserve all issues passed to it")
    void failureShouldPreserveAllIssues() {
        // Given
        List<ValidationIssue> issues = List.of(
                ValidationIssue.builder().code("ISSUE_A").message("Message A").build(),
                ValidationIssue.builder().code("ISSUE_B").message("Message B").build(),
                ValidationIssue.builder().code("ISSUE_C").message("Message C").build()
        );

        // When
        DeckValidationResult result = DeckValidationResult.failure(issues);

        // Then
        assertThat(result.getIssues()).hasSize(3);
        assertThat(result.getIssues()).extracting(ValidationIssue::getCode)
                .containsExactly("ISSUE_A", "ISSUE_B", "ISSUE_C");
    }

    // ── getIssues() immutability ───────────────────────────────────────────────

    @Test
    @DisplayName("getIssues() should return an unmodifiable list")
    void getIssuesShouldReturnUnmodifiableList() {
        // Given
        ValidationIssue issue = ValidationIssue.builder().code("X").message("Y").build();
        DeckValidationResult result = DeckValidationResult.failure(List.of(issue));

        // When / Then
        assertThatThrownBy(() -> result.getIssues().add(
                ValidationIssue.builder().code("Z").message("Z").build()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("failure() should not be affected by mutations to the original list")
    void failureShouldDefensiveCopyIssuesList() {
        // Given
        List<ValidationIssue> mutableIssues = new java.util.ArrayList<>();
        mutableIssues.add(ValidationIssue.builder().code("A").message("A").build());
        DeckValidationResult result = DeckValidationResult.failure(mutableIssues);

        // When — mutate the original list after building the result
        mutableIssues.add(ValidationIssue.builder().code("B").message("B").build());

        // Then — result should still have only 1 issue
        assertThat(result.getIssues()).hasSize(1);
    }

    // ── Lombok Generated Boilerplate (equals, hashCode, toString, builder, constructor) ───────────────────

    @Test
    @DisplayName("Lombok boilerplates check")
    void testLombokBoilerplate() {
        ValidationIssue issue1 = ValidationIssue.builder().code("CODE_1").message("Message 1").build();
        ValidationIssue issue2 = ValidationIssue.builder().code("CODE_2").message("Message 2").build();

        // No-args constructor
        DeckValidationResult resultNoArgs = new DeckValidationResult();
        assertThat(resultNoArgs.isValid()).isFalse();
        assertThat(resultNoArgs.getIssues()).isEmpty();

        // Setters / Getters
        resultNoArgs.setValid(true);
        assertThat(resultNoArgs.isValid()).isTrue();
        resultNoArgs.setIssues(new java.util.ArrayList<>(List.of(issue1)));
        assertThat(resultNoArgs.getIssues()).containsExactly(issue1);

        // Builder properties
        DeckValidationResult resultBuilder = DeckValidationResult.builder()
                .valid(true)
                .issues(new java.util.ArrayList<>(List.of(issue1)))
                .build();
        assertThat(resultBuilder.isValid()).isTrue();
        
        DeckValidationResult resultBuilderDefault = DeckValidationResult.builder()
                .valid(true)
                .build();
        assertThat(resultBuilderDefault.getIssues()).isEmpty();

        // Equals and HashCode
        DeckValidationResult r1 = new DeckValidationResult(true, List.of(issue1));
        DeckValidationResult r2 = new DeckValidationResult(true, List.of(issue1));
        DeckValidationResult rDifferentValid = new DeckValidationResult(false, List.of(issue1));
        DeckValidationResult rDifferentIssues = new DeckValidationResult(true, List.of(issue2));
        DeckValidationResult rEmptyIssues = new DeckValidationResult(true, List.of());

        // equals same object
        assertThat(r1.equals(r1)).isTrue();
        // equals null
        assertThat(r1.equals(null)).isFalse();
        // equals different class
        assertThat(r1.equals("not a result")).isFalse();
        // equals same values
        assertThat(r1.equals(r2)).isTrue();
        // equals different valid
        assertThat(r1.equals(rDifferentValid)).isFalse();
        // equals different issues
        assertThat(r1.equals(rDifferentIssues)).isFalse();
        // equals empty issues
        assertThat(r1.equals(rEmptyIssues)).isFalse();
        assertThat(rEmptyIssues.equals(r1)).isFalse();
        assertThat(rEmptyIssues.equals(new DeckValidationResult(true, List.of()))).isTrue();

        // hashCode consistency
        assertThat(r1.hashCode()).isEqualTo(r2.hashCode());
        assertThat(r1.hashCode()).isNotEqualTo(rDifferentValid.hashCode());
        assertThat(rEmptyIssues.hashCode()).isNotNull();

        // toString
        String toStringResult = r1.toString();
        assertThat(toStringResult).contains("valid=true");
        assertThat(toStringResult).contains("issues");
        
        // Builder toString
        String builderToString = DeckValidationResult.builder().toString();
        assertThat(builderToString).isNotNull();
    }
}

