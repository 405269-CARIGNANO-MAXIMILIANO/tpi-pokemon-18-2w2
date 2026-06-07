package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Step 6 — Calculates and applies final damage using the official formula:
 * (base + attacker modifiers) × weakness − resistance + defender modifiers, minimum 0.
 * Places 1 damage counter per 10 damage on the defender.
 */
@Component
public class DamageApplicationHandler extends AttackHandler {

    @Override
    public AttackContext handle(AttackContext ctx) {
        BigDecimal base = BigDecimal.valueOf(ctx.getAttack().getBaseDamage());

        if (base.compareTo(BigDecimal.ZERO) == 0) {
            AttackContext zeroDmg = ctx.withDamage(BigDecimal.ZERO);
            return next != null ? next.handle(zeroDmg) : zeroDmg;
        }

        BigDecimal afterAttackerMods = applyAttackerModifiers(base, ctx);
        BigDecimal afterWeakness     = applyWeakness(afterAttackerMods, ctx);
        BigDecimal afterResistance   = applyResistance(afterWeakness, ctx);
        BigDecimal finalDamage       = applyDefenderModifiers(afterResistance, ctx)
                                           .max(BigDecimal.ZERO);

        int counters = finalDamage.intValue() / 10;
        ctx.getDefender().addDamageCounters(counters);

        AttackContext result = ctx.withDamage(finalDamage);
        return next != null ? next.handle(result) : result;
    }

    private BigDecimal applyAttackerModifiers(BigDecimal damage, AttackContext ctx) {
        return ctx.getModifiers().stream()
            .filter(m -> m.getTarget() == DamageModifier.ModifierTarget.ATTACKER)
            .reduce(damage, (dmg, mod) -> mod.apply(dmg), BigDecimal::add);
    }

    private BigDecimal applyWeakness(BigDecimal damage, AttackContext ctx) {
        if (ctx.getDefender().getWeakness() == null) return damage;
        CardTypeEnum attackerType  = ctx.getAttacker().getCardType();
        CardTypeEnum weaknessType  = ctx.getDefender().getWeakness().getType();
        return weaknessType == attackerType
            ? damage.multiply(BigDecimal.valueOf(2))
            : damage;
    }

    private BigDecimal applyResistance(BigDecimal damage, AttackContext ctx) {
        if (ctx.getDefender().getResistance() == null) return damage;
        CardTypeEnum attackerType    = ctx.getAttacker().getCardType();
        CardTypeEnum resistanceType  = ctx.getDefender().getResistance().getType();
        return resistanceType == attackerType
            ? damage.subtract(BigDecimal.valueOf(20)).max(BigDecimal.ZERO)
            : damage;
    }

    private BigDecimal applyDefenderModifiers(BigDecimal damage, AttackContext ctx) {
        return ctx.getModifiers().stream()
            .filter(m -> m.getTarget() == DamageModifier.ModifierTarget.DEFENDER)
            .reduce(damage, (dmg, mod) -> mod.apply(dmg), BigDecimal::add);
    }
}
