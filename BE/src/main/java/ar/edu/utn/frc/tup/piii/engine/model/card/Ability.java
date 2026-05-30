package ar.edu.utn.frc.tup.piii.engine.model.card;

import java.util.Objects;

public final class Ability {

    private final String name;
    private final String description;
    private final CardType energyType;

    public Ability(String name, String description, CardType energyType) {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(description, "description must not be null");
        this.name = name;
        this.description = description;
        this.energyType = energyType;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public CardType getEnergyType() {
        return energyType;
    }
}
