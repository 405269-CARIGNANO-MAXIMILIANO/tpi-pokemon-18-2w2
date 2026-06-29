package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Step 5 — Applies external damage modifiers: persistent effects, Tool passives
 * (Muscle Band +20 attacker, Hard Charm -20 defender).
 */
@Component
public class ModifierHandler extends AttackHandler {

    private static final int MUSCLE_BAND_BONUS = 20;
    private static final int HARD_CHARM_REDUCTION = 20;

    @Override
    public AttackContext handle(AttackContext ctx) {
        AttackContext current = applyPreviousTurnEffects(ctx);
        current = applyToolPassives(current);
        return next != null ? next.handle(current) : current;
    }

    private AttackContext applyPreviousTurnEffects(AttackContext ctx) {
        List<DamageModifier> persistent = ctx.getGameState()
            .getPersistentModifiers(ctx.getAttacker().getId());

        AttackContext current = ctx;
        for (DamageModifier mod : persistent) {
            current = current.withModifier(mod);
        }
        return current;
    }

    private AttackContext applyToolPassives(AttackContext ctx) {
        AttackContext current = ctx;

        TrainerCard attackerTool = ctx.getAttacker().getEquippedTool();
        if (attackerTool != null && "Muscle Band".equals(attackerTool.getName())) {
            current = current.withModifier(DamageModifier.flat(MUSCLE_BAND_BONUS));
        }

        PokemonCard defender = ctx.getDefender();
        if (defender != null) {
            TrainerCard defenderTool = defender.getEquippedTool();
            if (defenderTool != null && "Hard Charm".equals(defenderTool.getName())) {
                current = current.withModifier(new DamageModifier() {
                    @Override
                    public BigDecimal apply(BigDecimal dmg) {
                        return dmg.subtract(BigDecimal.valueOf(HARD_CHARM_REDUCTION)).max(BigDecimal.ZERO);
                    }
                    @Override
                    public DamageModifier.ModifierTarget getTarget() {
                        return DamageModifier.ModifierTarget.DEFENDER;
                    }
                });
            }
        }

        return current;
    }
}
