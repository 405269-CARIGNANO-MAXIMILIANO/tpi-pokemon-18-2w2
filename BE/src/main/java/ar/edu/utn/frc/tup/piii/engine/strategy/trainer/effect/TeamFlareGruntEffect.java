package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.SupporterEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

import java.util.List;

/**
 * Team Flare Grunt — discard 1 Energy attached to your opponent's Active Pokémon.
 * If the opponent's Active Pokémon has no Energy, this card cannot be played.
 */
public class TeamFlareGruntEffect implements SupporterEffectStrategy {

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        PokemonCard opponentActive = ctx.opponentPlayer().getActivePokemon();
        if (opponentActive == null) {
            return EffectResult.failure("Team Flare Grunt: opponent has no Active Pokémon.");
        }
        if (opponentActive.getAttachedEnergies().isEmpty()) {
            return EffectResult.failure("Team Flare Grunt: opponent's Active Pokémon has no Energy attached.");
        }

        List<EnergyCard> discarded = opponentActive.detachEnergies(1);
        discarded.forEach(ctx.opponentPlayer()::addToDiscard);

        return EffectResult.ok("Team Flare Grunt: discarded 1 Energy from " + opponentActive.getName() + ".");
    }
}
