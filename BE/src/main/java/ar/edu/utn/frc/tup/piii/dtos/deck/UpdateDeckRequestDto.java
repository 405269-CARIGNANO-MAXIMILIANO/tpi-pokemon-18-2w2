package ar.edu.utn.frc.tup.piii.dtos.deck;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request body for updating an existing deck.
 *
 * <p>Both the name and the full card list must be provided on every update.
 * Partial updates are not supported; the entire card list is replaced.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateDeckRequestDto {

    /**
     * New human-readable name for the deck. Must be unique per player.
     */
    @NotBlank(message = "Deck name must not be blank")
    @Size(max = 50, message = "Deck name must not exceed 50 characters")
    private String name;

    /**
     * Complete replacement card list. Replaces the deck's current card list entirely.
     * Must contain exactly 60 card IDs from the XY1 set for the deck to be marked valid.
     */
    @NotNull(message = "Card list must not be null")
    private List<String> cardIds;
}
