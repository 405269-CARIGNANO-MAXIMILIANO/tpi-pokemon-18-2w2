package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import java.util.Objects;

public final class Ability {

    private final String name;
    private final String description;
    private final CardTypeEnum energyType;

    public Ability(String name, String description, CardTypeEnum energyType) {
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

    public CardTypeEnum getEnergyType() {
        return energyType;
    }
}
