package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.List;
import java.util.UUID;

/**
 * The viewing player's own state — full visibility of their hand.
 * Prize cards are face-down even for their owner, so only the remaining count is exposed.
 */
public record PlayerViewDto(
        UUID playerId,
        PokemonViewDto activePokemon,
        List<PokemonViewDto> bench,
        List<CardViewDto> hand,
        int handCount,
        int deckCount,
        List<CardViewDto> discardPile,
        int prizesRemaining,
        int points
) {
}
