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
}
