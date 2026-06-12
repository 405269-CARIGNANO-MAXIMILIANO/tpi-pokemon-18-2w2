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
 * Request body for creating a new deck.
 *
 * <p>The {@code cardIds} list must contain exactly 60 card IDs from the XY1 set
 * (e.g. {@code "xy1-6"}). Full rule validation is performed by {@code DeckValidator}
 * inside {@code DeckServiceImpl} before the deck is persisted.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateDeckRequestDto {

    /**
     * Human-readable name for the deck. Must be unique per player.
     */
    @NotBlank(message = "Deck name must not be blank")
    @Size(max = 50, message = "Deck name must not exceed 50 characters")
    private String name;

    /**
     * Ordered list of card IDs that make up the deck.
     * Each ID must correspond to a card present in the local cache (XY1 set).
     */
    @NotNull(message = "Card list must not be null")
    private List<String> cardIds;
}
