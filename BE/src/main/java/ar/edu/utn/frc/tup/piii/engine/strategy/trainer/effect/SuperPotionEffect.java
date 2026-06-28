package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.ItemEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

import java.util.List;

/**
 * Super Potion — remove 4 damage counters from 1 of your Pokémon.
 * If that Pokémon has damage counters, you must discard 1 Energy attached to it.
 * If the Pokémon has no damage, this card has no effect.
 * Target is resolved from {@code action.targetId()} or falls back to the Active Pokémon.
 */
public class SuperPotionEffect implements ItemEffectStrategy {

    private static final int COUNTERS_HEALED = 4;

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        PlayerGameState ps = ctx.actingPlayer();

        PokemonCard target = resolveTarget(ps, ctx.action().getTargetId());
        if (target == null) {
            return EffectResult.failure("Super Potion: no hay Pokémon objetivo.");
        }
        if (target.getDamageCounters() == 0) {
            return EffectResult.failure("Super Potion: " + target.getName() + " no tiene daño.");
        }
        if (target.getAttachedEnergies().isEmpty()) {
            return EffectResult.failure("Super Potion: " + target.getName()
                    + " no tiene energía para descartar.");
        }

        target.removeDamageCounters(COUNTERS_HEALED);

        List<EnergyCard> discarded = target.detachEnergies(1);
        discarded.forEach(ps::addToDiscard);

        return EffectResult.ok("Super Potion: " + target.getName()
                + " curado 40 de daño. Se descartó 1 energía.");
    }

    private PokemonCard resolveTarget(PlayerGameState ps, String targetId) {
        if (targetId != null && !targetId.isBlank()) {
            return ps.findInPlayById(targetId).orElse(null);
        }
        return ps.getActivePokemon();
    }
}
