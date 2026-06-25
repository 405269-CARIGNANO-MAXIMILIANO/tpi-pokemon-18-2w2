package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.List;
import java.util.UUID;

/**
 * The opponent's state, redacted for the viewing player.
 * The opponent's hand is NEVER sent — only its card count.
 * The deck order is hidden (count only) and prize cards are hidden (count only).
 */
public record OpponentViewDto(
        UUID playerId,
        PokemonViewDto activePokemon,
        List<PokemonViewDto> bench,
        int handCount,
        int deckCount,
        List<CardViewDto> discardPile,
        int prizesRemaining,
        int points
) {
}
