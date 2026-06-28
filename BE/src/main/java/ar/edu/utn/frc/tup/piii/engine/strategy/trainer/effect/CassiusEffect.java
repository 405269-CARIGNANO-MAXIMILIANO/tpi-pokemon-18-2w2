package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.SupporterEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

import java.util.List;

/**
 * Cassius — shuffle 1 of your Pokémon and all cards attached to it into your deck.
 * Target resolved from action.getTargetId(); falls back to active Pokémon.
 */
public class CassiusEffect implements SupporterEffectStrategy {

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        PlayerGameState ps = ctx.actingPlayer();
        String targetId = ctx.action().getTargetId();

        PokemonCard target = resolveTarget(ps, targetId);
        if (target == null) {
            return EffectResult.failure("Cassius: no se encontró un Pokémon objetivo.");
        }

        // Remove from its current zone (no discard)
        if (target.equals(ps.getActivePokemon())) {
            ps.removeActivePokemon();
        } else {
            if (!ps.removeFromBench(target)) {
                return EffectResult.failure("Cassius: el Pokémon objetivo no está en juego.");
            }
        }

        // Detach tool → back to deck
        TrainerCard tool = target.detachTool();
        if (tool != null) ps.returnCardToDeck(tool);

        // Detach all energies → back to deck
        List<EnergyCard> energies = target.detachEnergies(target.getAttachedEnergies().size());
        energies.forEach(ps::returnCardToDeck);

        // Return the Pokémon itself → back to deck
        ps.returnCardToDeck(target);
        ps.shuffle();

        return EffectResult.ok("Cassius: " + target.getName() + " y sus cartas adjuntas fueron barajadas al mazo.");
    }

    private PokemonCard resolveTarget(PlayerGameState ps, String targetId) {
        if (targetId == null) return ps.getActivePokemon();
        if (ps.getActivePokemon() != null && ps.getActivePokemon().getId().equals(targetId)) {
            return ps.getActivePokemon();
        }
        return ps.getBench().stream()
                .filter(p -> p.getId().equals(targetId))
                .findFirst()
                .orElse(null);
    }
}
