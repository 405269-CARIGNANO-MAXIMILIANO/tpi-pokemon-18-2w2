package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;

import java.util.Objects;

public final class Resistance {

    private final CardTypeEnum type;
    private final String value;

    public Resistance(CardTypeEnum type, String value) {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(value, "value must not be null");
        this.type = type;
        this.value = value;
    }

    public CardTypeEnum getType() { return type; }
    public String getValue() { return value; }
}
