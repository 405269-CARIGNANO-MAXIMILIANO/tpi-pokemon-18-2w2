package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.StackableStatus;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.SupporterEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;

import java.util.EnumSet;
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
            return EffectResult.failure("Cassius: no target Pokémon found.");
        }

        boolean wasActive = target.equals(ps.getActivePokemon());

        // Cannot return the active Pokémon if there is no bench Pokémon to promote
        if (wasActive && ps.getBench().isEmpty()) {
            return EffectResult.failure("Cassius: no puedes usar Cassius sin un Pokémon en la banca para promover.");
        }

        // Remove from its current zone (no discard)
        if (wasActive) {
            ps.removeActivePokemon();
        } else {
            if (!ps.removeFromBench(target)) {
                return EffectResult.failure("Cassius: target Pokémon is not in play.");
            }
        }

        // Clear all status effects before returning to deck
        target.setPrimaryStatus(StatusEffectEnum.NONE);
        target.setStackableStatuses(EnumSet.noneOf(StackableStatus.class));

        // Detach tool → back to deck
        TrainerCard tool = target.detachTool();
        if (tool != null) ps.returnCardToDeck(tool);

        // Detach all energies → back to deck
        List<EnergyCard> energies = target.detachEnergies(target.getAttachedEnergies().size());
        energies.forEach(ps::returnCardToDeck);

        // Collect previous evolutions (full chain)
        List<String> chainNames = new java.util.ArrayList<>();
        chainNames.add(target.getName());
        PokemonCard prev = target.getPreviousEvolution();
        while (prev != null) {
            chainNames.add(prev.getName());
            PokemonCard next = prev.getPreviousEvolution();
            prev.setPreviousEvolution(null);
            ps.returnCardToDeck(prev);
            prev = next;
        }
        target.setPreviousEvolution(null);
        ps.returnCardToDeck(target);
        ps.shuffle();

        // If the active was returned and there is a bench, auto-promote the first bench Pokémon
        if (wasActive && !ps.getBench().isEmpty()) {
            ps.promoteFromBench(ps.getBench().get(0));
        }

        String chain = String.join(" → ", chainNames);
        return EffectResult.ok("Cassius: " + chain + " (+ attached cards) shuffled into deck.");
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
