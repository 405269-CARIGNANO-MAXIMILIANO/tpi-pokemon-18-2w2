package ar.edu.utn.frc.tup.piii.dtos.deck;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Aggregated result of running all deck validation rules via {@code DeckValidator}.
 *
 * <p>Unlike the engine's {@link ar.edu.utn.frc.tup.piii.engine.model.ValidationResult},
 * which handles single-rule pass/fail checks during gameplay, this class is
 * specific to the Deck Builder domain and collects <em>every</em> rule violation
 * found in a deck so the player can fix them all at once.
 *
 * <p>Usage pattern:
 * <pre>{@code
 * DeckValidationResult result = deckValidator.isValidDeck(cards);
 * if (!result.isValid()) {
 *     result.getIssues().forEach(issue -> log.warn(issue.getMessage()));
 * }
 * }</pre>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeckValidationResult {

    /**
     * {@code true} when the deck satisfies every validation rule and is ready to play.
     */
    private boolean valid;

    /**
     * Ordered list of all issues found during validation.
     * Empty when {@link #isValid()} is {@code true}.
     */
    @Builder.Default
    private List<ValidationIssue> issues = new ArrayList<>();

    /**
     * Creates a result representing a fully valid deck with no issues.
     *
     * @return a {@code DeckValidationResult} with {@code valid = true} and an empty issue list
     */
    public static DeckValidationResult ok() {
        return DeckValidationResult.builder()
                .valid(true)
                .issues(new ArrayList<>())
                .build();
    }

    /**
     * Creates a result representing a deck that failed one or more rules.
     *
     * @param issues the list of validation issues found; must not be {@code null}
     * @return a {@code DeckValidationResult} with {@code valid = false} and the given issues
     */
    public static DeckValidationResult failure(List<ValidationIssue> issues) {
        return DeckValidationResult.builder()
                .valid(false)
                .issues(new ArrayList<>(issues))
                .build();
    }

    /**
     * Returns an unmodifiable view of the issue list to prevent accidental mutation
     * after the result has been built.
     *
     * @return read-only list of validation issues
     */
    public List<ValidationIssue> getIssues() {
        return Collections.unmodifiableList(issues);
    }
}
