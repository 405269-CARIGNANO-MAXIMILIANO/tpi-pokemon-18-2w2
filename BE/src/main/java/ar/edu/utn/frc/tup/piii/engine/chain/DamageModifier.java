package ar.edu.utn.frc.tup.piii.engine.chain;

import java.math.BigDecimal;

@FunctionalInterface
public interface DamageModifier {

    BigDecimal apply(BigDecimal currentDamage);

    default ModifierTarget getTarget() {
        return ModifierTarget.ATTACKER;
    }

    enum ModifierTarget {
        ATTACKER,
        DEFENDER
    }

    static DamageModifier weakness() {
        return dmg -> dmg.multiply(BigDecimal.valueOf(2));
    }

    static DamageModifier resistance() {
        return dmg -> dmg.subtract(BigDecimal.valueOf(20)).max(BigDecimal.ZERO);
    }

    static DamageModifier flat(int delta) {
        return dmg -> dmg.add(BigDecimal.valueOf(delta));
    }
}
