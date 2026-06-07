package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.SuperTypeEnum;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class EnergyCard extends Card {

    private final EnergyTypeEnum energyType;
    private final List<EnergyTypeEnum> provides;
    private final boolean isBasic;

    public EnergyCard(String id, String name, List<Ability> abilities, boolean shiny,
                      EnergyTypeEnum energyType, List<EnergyTypeEnum> provides, boolean isBasic) {
        super(id, name, SuperTypeEnum.ENERGY, null, abilities, shiny);
        Objects.requireNonNull(energyType, "energyType must not be null");
        Objects.requireNonNull(provides, "provides must not be null");
        if (provides.isEmpty()) {
            throw new IllegalArgumentException("provides must not be empty");
        }
        this.energyType = energyType;
        this.provides = Collections.unmodifiableList(provides);
        this.isBasic = isBasic;
    }

    public EnergyTypeEnum getEnergyType() { return energyType; }
    public List<EnergyTypeEnum> getProvides() { return provides; }
    public boolean isBasic() { return isBasic; }
}
