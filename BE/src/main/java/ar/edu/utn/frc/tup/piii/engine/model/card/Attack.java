package ar.edu.utn.frc.tup.piii.engine.model.card;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class Attack {

    private final String name;
    private final String description;
    private final String damage;
    private final List<CardType> energyCost;

    public Attack(String name, String description, String damage, List<CardType> energyCost) {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(description, "description must not be null");
        Objects.requireNonNull(energyCost, "energyCost must not be null");
        this.name = name;
        this.description = description;
        this.damage = damage;
        this.energyCost = Collections.unmodifiableList(energyCost);
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getDamage() { return damage; }
    public List<CardType> getEnergyCost() { return energyCost; }
}
