package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.engine.model.StatusEffect;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Value
@Builder(toBuilder = true)
public class PokemonCard {

    UUID id;
    String name;
    BigDecimal maxHp;
    BigDecimal currentHp;
    List<Attack> attacks;

    @Builder.Default
    StatusEffect statusEffect = StatusEffect.NONE;
}
