package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.ItemEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

/**
 * Professor's Letter — search your deck for up to 2 Basic Energy cards,
 * reveal them and put them in your hand. Shuffle your deck afterward.
 */
public class ProfessorsLetterEffect implements ItemEffectStrategy {

    private static final int ENERGY_TO_SEARCH = 2;

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        PlayerGameState ps = ctx.actingPlayer();

        int found = ps.moveBasicEnergyToHand(ENERGY_TO_SEARCH);
        ps.shuffle();

        if (found == 0) {
            return EffectResult.ok("Professor's Letter: no hay Energía Básica en el mazo.");
        }
        return EffectResult.ok("Professor's Letter: " + found
                + " Energía(s) Básica(s) agregada(s) a tu mano.");
    }
}
