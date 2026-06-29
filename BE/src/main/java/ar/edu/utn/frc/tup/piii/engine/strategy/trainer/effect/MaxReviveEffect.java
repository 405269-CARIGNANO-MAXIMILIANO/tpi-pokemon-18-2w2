package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.ItemEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

import java.util.List;

/**
 * Max Revive — put 1 Pokémon from your discard pile on top of your deck.
 * Target resolved from action.getTargetId() or first Pokémon found in discard.
 */
public class MaxReviveEffect implements ItemEffectStrategy {

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        PlayerGameState ps = ctx.actingPlayer();

        List<PokemonCard> pokemonInDiscard = ps.getDiscardPile().stream()
                .filter(c -> c instanceof PokemonCard)
                .map(c -> (PokemonCard) c)
                .toList();

        if (pokemonInDiscard.isEmpty()) {
            return EffectResult.failure("Max Revive: no Pokémon in discard pile.");
        }

        String targetId = ctx.action().getTargetId();
        PokemonCard target = pokemonInDiscard.stream()
                .filter(p -> p.getId().equals(targetId))
                .findFirst()
                .orElse(pokemonInDiscard.get(0));

        ps.removeFromDiscard(target);
        ps.addToTopOfDeck(target);

        return EffectResult.ok("Max Revive: " + target.getName() + " placed on top of deck.");
    }
}
