package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Step 5 — Applies external damage modifiers: persistent effects from the opponent's
 * previous turn (e.g. "during your opponent's next turn, attacks do 20 more damage").
 * Stadium and Tool effects are resolved here when those card types are implemented.
 */
@Component
public class ModifierHandler extends AttackHandler {

    @Override
    public AttackContext handle(AttackContext ctx) {
        AttackContext current = applyPreviousTurnEffects(ctx);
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
}
