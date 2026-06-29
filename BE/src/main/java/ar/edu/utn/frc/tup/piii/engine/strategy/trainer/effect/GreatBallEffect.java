package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.ItemEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

import java.util.List;

/**
 * Great Ball — look at the top 7 cards of your deck. You may put 1 Pokémon you find there
 * into your hand. Put the rest back and shuffle.
 * Target resolved from action.getTargetId(); if no Pokémon is chosen, all cards go back.
 */
public class GreatBallEffect implements ItemEffectStrategy {

    private static final int CARDS_TO_LOOK = 7;

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        PlayerGameState ps = ctx.actingPlayer();

        if (ps.getDeckSize() == 0) {
            return EffectResult.failure("Great Ball: deck is empty.");
        }

        List<Card> revealed = ps.removeTopCards(CARDS_TO_LOOK);

        String targetId = ctx.action().getTargetId();
        PokemonCard chosen = null;

        if (targetId != null && !targetId.isBlank()) {
            chosen = revealed.stream()
                    .filter(c -> c instanceof PokemonCard && c.getId().equals(targetId))
                    .map(c -> (PokemonCard) c)
                    .findFirst()
                    .orElse(null);
        }

        if (chosen != null) {
            revealed.remove(chosen);
            ps.addToHand(chosen);
        }

        // Return remaining cards to bottom of deck then shuffle
        revealed.forEach(ps::returnCardToDeck);
        ps.shuffle();

        if (chosen != null) {
            return EffectResult.ok("Great Ball: " + chosen.getName() + " added to hand.");
        }
        long pokemonFound = revealed.stream().filter(c -> c instanceof PokemonCard).count();
        return EffectResult.ok("Great Ball: looked at " + (revealed.size()) + " cards, no Pokémon taken."
                + (pokemonFound > 0 ? " (" + pokemonFound + " Pokémon available but none selected.)" : ""));
    }
}
