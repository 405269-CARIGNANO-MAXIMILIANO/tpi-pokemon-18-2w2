package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.ItemEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

import java.util.List;

/**
 * Red Card — your opponent shuffles their hand into their deck and draws 4 cards.
 */
public class RedCardEffect implements ItemEffectStrategy {

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        PlayerGameState opponent = ctx.opponentPlayer();

        if (opponent.getHand().isEmpty()) {
            return EffectResult.failure("Red Card: opponent has no cards in hand.");
        }

        opponent.returnHandToDeck();
        opponent.shuffle();
        List<?> drawn = opponent.drawCards(4);

        return EffectResult.ok("Red Card: opponent shuffled their hand and drew " + drawn.size() + " cards.");
    }
}
