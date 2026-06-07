package ar.edu.utn.frc.tup.piii.engine.model.card;

import java.util.Objects;

public final class Resistance {

    private final CardType type;
    private final String value;

    public Resistance(CardType type, String value) {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(value, "value must not be null");
        this.type = type;
        this.value = value;
    }

    public CardType getType() { return type; }
    public String getValue() { return value; }
}
