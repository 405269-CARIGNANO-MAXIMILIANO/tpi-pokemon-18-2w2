package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackHandler;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Step 6 — Applies the final damage to the defending Pokémon and places its damage counters.
 *
 * <p>The actual math (base + attacker modifiers × weakness − resistance + defender modifiers,
 * minimum 0) lives in the dedicated {@link DamageCalculator} component so it stays isolated and
 * independently testable; this handler only delegates the calculation and performs the board
 * side effect (placing 1 damage counter per 10 damage).</p>
 */
@Component
public class DamageApplicationHandler extends AttackHandler {

    private final DamageCalculator damageCalculator;

    public DamageApplicationHandler(DamageCalculator damageCalculator) {
        this.damageCalculator = damageCalculator;
    }

    @Override
    public AttackContext handle(AttackContext ctx) {
        BigDecimal finalDamage = damageCalculator.calculate(ctx);

        int counters = damageCalculator.damageCounters(finalDamage);
        if (counters > 0) {
            ctx.getDefender().addDamageCounters(counters);
        }

        AttackContext result = ctx.withDamage(finalDamage);
        return next != null ? next.handle(result) : result;
    }
}
