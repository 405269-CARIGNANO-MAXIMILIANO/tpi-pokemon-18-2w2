package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.ItemEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

import java.util.List;

/**
 * Evosoda — search your deck for a card that evolves from 1 of your Pokémon and put it onto
 * that Pokémon (ignoring the usual "can't evolve first turn" rule). Shuffle your deck afterward.
 * Target: action.getTargetId() → the Pokémon in play to evolve.
 * Secondary (optional): action.getTargetId2() → the evolution card id in deck to use.
 */
public class EvosodaEffect implements ItemEffectStrategy {

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        PlayerGameState ps = ctx.actingPlayer();
        String targetId = ctx.action().getTargetId();

        // Resolve Pokémon to evolve (active or bench)
        PokemonCard target = resolveTarget(ps, targetId);
        if (target == null) {
            return EffectResult.failure("Evosoda: no target Pokémon found.");
        }

        int currentTurn = ctx.state().getTurnNumber();
        if (currentTurn == 1) {
            return EffectResult.failure("Evosoda: cannot be used on the first turn.");
        }
        if (target.getEntryTurn() == currentTurn) {
            return EffectResult.failure("Evosoda: " + target.getName() + " was put into play this turn.");
        }

        // Find evolution card in deck
        List<PokemonCard> candidates = ps.getDeck().stream()
                .filter(c -> c instanceof PokemonCard)
                .map(c -> (PokemonCard) c)
                .filter(p -> target.getName().equalsIgnoreCase(p.getEvolvesFrom()))
                .toList();

        if (candidates.isEmpty()) {
            return EffectResult.failure("Evosoda: no evolution for " + target.getName() + " found in deck.");
        }

        PokemonCard evolution = candidates.get(0);

        if (!ps.evolveFromDeck(target, evolution)) {
            return EffectResult.failure("Evosoda: could not evolve " + target.getName() + ".");
        }

        ps.shuffle();
        return EffectResult.ok("Evosoda: " + target.getName() + " evolved into " + evolution.getName() + ".");
    }

    private PokemonCard resolveTarget(PlayerGameState ps, String targetId) {
        if (targetId == null || targetId.isBlank()) {
            return ps.getActivePokemon();
        }
        if (ps.getActivePokemon() != null && ps.getActivePokemon().getId().equals(targetId)) {
            return ps.getActivePokemon();
        }
        return ps.getBench().stream()
                .filter(p -> p.getId().equals(targetId))
                .findFirst()
                .orElse(null);
    }
}
