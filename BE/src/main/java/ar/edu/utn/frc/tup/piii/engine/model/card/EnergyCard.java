package ar.edu.utn.frc.tup.piii.engine.model.card;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class EnergyCard extends Card {

    private final EnergyType energyType;
    private final List<EnergyType> provides;
    private final boolean isBasic;

    public EnergyCard(String id, String name, List<Ability> abilities, boolean shiny,
                      EnergyType energyType, List<EnergyType> provides, boolean isBasic) {
        super(id, name, SuperType.ENERGY, null, abilities, shiny);
        Objects.requireNonNull(energyType, "energyType must not be null");
        Objects.requireNonNull(provides, "provides must not be null");
        if (provides.isEmpty()) {
            throw new IllegalArgumentException("provides must not be empty");
        }
        this.energyType = energyType;
        this.provides = Collections.unmodifiableList(provides);
        this.isBasic = isBasic;
    }

    public EnergyType getEnergyType() { return energyType; }
    public List<EnergyType> getProvides() { return provides; }
    public boolean isBasic() { return isBasic; }
}
