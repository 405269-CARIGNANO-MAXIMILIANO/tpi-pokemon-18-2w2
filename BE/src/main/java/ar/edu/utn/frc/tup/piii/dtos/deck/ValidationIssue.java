package ar.edu.utn.frc.tup.piii.dtos.deck;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a single validation problem found in a deck.
 *
 * <p>Each issue carries a {@code code} (machine-readable) and a {@code message}
 * (human-readable) so clients can both display the error to the player and
 * react programmatically to specific rule violations.
 *
 * <p>Instances are created by {@code DeckValidator} methods and collected
 * inside a {@link DeckValidationResult}.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ValidationIssue {

    /**
     * Machine-readable code identifying the broken rule.
     * Examples: {@code INVALID_DECK_SIZE}, {@code CARD_LIMIT_EXCEEDED},
     * {@code TOO_MANY_ENERGY_TYPES}, {@code NO_BASIC_POKEMON}, {@code ACE_SPEC_LIMIT_EXCEEDED}.
     */
    private String code;

    /**
     * Human-readable description of the validation failure, ready to be shown in the UI.
     * Example: {@code "The deck must have exactly 60 cards (current: 58)"}.
     */
    private String message;
}
