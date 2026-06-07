package ar.edu.utn.frc.tup.piii.engine.model.card;

import java.util.List;
import java.util.Objects;

public class TrainerCard extends Card {

    private final TrainerType trainerType;
    private final String effect;
    private final boolean supportsMultiple;

    public TrainerCard(String id, String name, List<Ability> abilities, boolean shiny,
                       TrainerType trainerType, String effect, boolean supportsMultiple) {
        super(id, name, SuperType.TRAINER, null, abilities, shiny);
        Objects.requireNonNull(trainerType, "trainerType must not be null");
        Objects.requireNonNull(effect, "effect must not be null");
        if (effect.isBlank()) {
            throw new IllegalArgumentException("effect must not be blank");
        }
        this.trainerType = trainerType;
        this.effect = effect;
        this.supportsMultiple = supportsMultiple;
    }

    public TrainerType getTrainerType() { return trainerType; }
    public String getEffect() { return effect; }
    public boolean isSupportsMultiple() { return supportsMultiple; }
}
