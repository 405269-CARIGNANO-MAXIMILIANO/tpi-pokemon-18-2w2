package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.SupporterEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

import java.util.List;

/** Professor Sycamore — discard your entire hand, then draw 7 cards. */
public class ProfessorSycamoreEffect implements SupporterEffectStrategy {

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        PlayerGameState ps = ctx.actingPlayer();

        List<Card> discarded = List.copyOf(ps.getHand());
        discarded.forEach(ps::addToDiscard);
        discarded.forEach(ps::removeFromHand);

        List<?> drawn = ps.drawCards(7);
        return EffectResult.ok("Professor Sycamore: descartaste " + discarded.size()
                + " cartas y robaste " + drawn.size() + ".");
    }
}
