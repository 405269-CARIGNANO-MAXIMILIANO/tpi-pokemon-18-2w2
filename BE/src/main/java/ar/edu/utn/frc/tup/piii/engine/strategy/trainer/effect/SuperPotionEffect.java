package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.ItemEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

import java.util.List;

/**
 * Super Potion — heal 60 damage (6 counters) from 1 of your Pokémon, then discard 1 attached Energy.
 * Target is resolved from {@code action.targetId()} or falls back to the Active Pokémon.
 */
public class SuperPotionEffect implements ItemEffectStrategy {

    private static final int COUNTERS_HEALED = 6;

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        PlayerGameState ps = ctx.actingPlayer();

        PokemonCard target = resolveTarget(ps, ctx.action().getTargetId());
        if (target == null) {
            return EffectResult.failure("Super Potion: no target Pokémon found.");
        }
        if (target.getDamageCounters() == 0) {
            return EffectResult.failure("Super Potion: " + target.getName() + " has no damage counters.");
        }
        if (target.getAttachedEnergies().isEmpty()) {
            return EffectResult.failure("Super Potion: " + target.getName() + " has no Energy to discard.");
        }

        target.removeDamageCounters(COUNTERS_HEALED);

        List<EnergyCard> discarded = target.detachEnergies(1);
        discarded.forEach(ps::addToDiscard);

        return EffectResult.ok("Super Potion: healed 60 damage from " + target.getName()
                + ". Discarded 1 Energy.");
    }

    private PokemonCard resolveTarget(PlayerGameState ps, String targetId) {
        if (targetId != null && !targetId.isBlank()) {
            return ps.findInPlayById(targetId).orElse(null);
        }
        return ps.getActivePokemon();
    }
}
