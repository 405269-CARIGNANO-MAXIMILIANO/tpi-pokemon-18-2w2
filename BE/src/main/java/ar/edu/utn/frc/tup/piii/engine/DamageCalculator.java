package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * RF-01c step 6 — pure calculation of the final damage dealt to a defending Pokémon.
 *
 * <p>Applies the official sequence:
 * {@code (base + attacker modifiers) × weakness − resistance + defender modifiers},
 * clamped to a minimum of 0.</p>
 *
 * <p>This component is intentionally <strong>stateless and side-effect free</strong>: it never
 * mutates the board (it does not place damage counters). The attack pipeline's
 * {@link ar.edu.utn.frc.tup.piii.engine.chain.handlers.DamageApplicationHandler} delegates the
 * math here and then applies the result, keeping the calculation isolated and trivially testable
 * (RNF-02).</p>
 */
@Component
public class DamageCalculator {

    /**
     * Computes the final damage for the given attack context. An attack whose base damage is 0
     * (effect-only attacks) deals 0 regardless of weakness/resistance/modifiers.
     *
     * @return the final damage, never negative
     */
    public BigDecimal calculate(AttackContext ctx) {
        BigDecimal base = BigDecimal.valueOf(ctx.getAttack().getBaseDamage());
        if (base.signum() == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal afterAttackerMods = applyAttackerModifiers(base, ctx);
        BigDecimal afterWeakness     = applyWeakness(afterAttackerMods, ctx);
        BigDecimal afterResistance   = applyResistance(afterWeakness, ctx);
        return applyDefenderModifiers(afterResistance, ctx).max(BigDecimal.ZERO);
    }

    /** Number of 10-damage counters a given final damage translates to (1 counter per 10 damage). */
    public int damageCounters(BigDecimal finalDamage) {
        return finalDamage.intValue() / 10;
    }

    private BigDecimal applyAttackerModifiers(BigDecimal damage, AttackContext ctx) {
        return ctx.getModifiers().stream()
                .filter(m -> m.getTarget() == DamageModifier.ModifierTarget.ATTACKER)
                .reduce(damage, (dmg, mod) -> mod.apply(dmg), BigDecimal::add);
    }

    /** Defender takes ×2 when the attacker's type matches the defender's Weakness type.
     *  Shadow Circle suppresses weakness for Pokémon with Darkness energy attached. */
    private BigDecimal applyWeakness(BigDecimal damage, AttackContext ctx) {
        if (ctx.getDefender().getWeakness() == null) {
            return damage;
        }
        if (isShadowCircleActive(ctx)) {
            return damage;
        }
        CardTypeEnum attackerType = ctx.getAttacker().getCardType();
        CardTypeEnum weaknessType = ctx.getDefender().getWeakness().getType();
        return weaknessType == attackerType
                ? damage.multiply(BigDecimal.valueOf(2))
                : damage;
    }

    private boolean isShadowCircleActive(AttackContext ctx) {
        if (!(ctx.getGameState() instanceof ActiveState active)) return false;
        TrainerCard stadium = active.getStadiumCard();
        if (stadium == null || !"Shadow Circle".equals(stadium.getName())) return false;
        return ctx.getDefender().getAttachedEnergies().stream()
                .anyMatch(e -> EnergyTypeEnum.DARKNESS.equals(e.getEnergyType()));
    }

    /** Defender takes −20 (minimum 0) when the attacker's type matches its Resistance type. */
    private BigDecimal applyResistance(BigDecimal damage, AttackContext ctx) {
        if (ctx.getDefender().getResistance() == null) {
            return damage;
        }
        CardTypeEnum attackerType   = ctx.getAttacker().getCardType();
        CardTypeEnum resistanceType = ctx.getDefender().getResistance().getType();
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
