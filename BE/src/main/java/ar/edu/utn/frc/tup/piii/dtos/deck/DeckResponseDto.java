package ar.edu.utn.frc.tup.piii.dtos.deck;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Response DTO representing a player's deck.
 *
 * <p>Returned by all {@code DeckController} endpoints. The {@code valid} flag
 * indicates whether the deck currently satisfies every official TCG rule.
 * The {@code issues} list is populated only when {@code valid} is {@code false},
 * allowing the UI to display actionable feedback to the player.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeckResponseDto {

    /** Unique identifier of the deck. */
    private UUID id;

    /** ID of the player who owns this deck. */
    private UUID playerId;

    /** Human-readable name of the deck. */
    private String name;

    /** Ordered list of card IDs contained in the deck. */
    private List<String> cardIds;

    /** Total number of cards in the deck. */
    private int cardCount;

    /** Number of distinct energy types present in the deck. */
    private int energyTypeCount;

    /**
     * Whether the deck satisfies all official TCG rules.
     * Only valid decks can be used to start a game.
     */
    private boolean valid;

    /**
     * List of rule violations found during the last validation.
     * Empty when {@link #isValid()} is {@code true}.
     */
    private List<ValidationIssue> issues;

    /** Timestamp when the deck was first created. */
    private LocalDateTime createdAt;

    /** Timestamp of the most recent update to this deck. */
    private LocalDateTime updatedAt;
}
