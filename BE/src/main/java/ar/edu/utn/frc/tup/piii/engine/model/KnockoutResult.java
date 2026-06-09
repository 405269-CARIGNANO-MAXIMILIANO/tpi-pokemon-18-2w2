package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import lombok.Builder;
import lombok.Value;

import java.util.UUID;

@Value
@Builder
public class KnockoutResult {

    PokemonCard defeatedPokemon;
    UUID ownerId;
    UUID opponentId;
    int prizeCardsGranted;
    boolean replacementRequired;
    boolean gameEnded;
    VictoryResult victoryResult;
}
