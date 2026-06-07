package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.engine.model.StatusEffect;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Attack {

    private final String name;
    private final int baseDamage;
    private final Map<EnergyType, Integer> energyCost;
    private final String effect;
    private final List<StatusEffect> specialConditions;
    private final DamageType damageType;

    public Attack(String name, int baseDamage, Map<EnergyType, Integer> energyCost,
                  String effect, List<StatusEffect> specialConditions, DamageType damageType) {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(energyCost, "energyCost must not be null");
        Objects.requireNonNull(specialConditions, "specialConditions must not be null");
        Objects.requireNonNull(damageType, "damageType must not be null");
        if (baseDamage < 0) {
            throw new IllegalArgumentException("baseDamage must be >= 0");
        }
        this.name = name;
        this.baseDamage = baseDamage;
        this.energyCost = Collections.unmodifiableMap(energyCost);
        this.effect = effect;
        this.specialConditions = Collections.unmodifiableList(specialConditions);
        this.damageType = damageType;
    }

    public String getName() { return name; }
    public int getBaseDamage() { return baseDamage; }
    public Map<EnergyType, Integer> getEnergyCost() { return energyCost; }
    public String getEffect() { return effect; }
    public List<StatusEffect> getSpecialConditions() { return specialConditions; }
    public DamageType getDamageType() { return damageType; }
}
