package ar.edu.utn.frc.tup.piii.engine.model.card;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.util.List;

@Value
@Builder
public class Attack {

    String name;
    BigDecimal baseDamage;
    List<String> energyCost;
    String effectDescription;
}
