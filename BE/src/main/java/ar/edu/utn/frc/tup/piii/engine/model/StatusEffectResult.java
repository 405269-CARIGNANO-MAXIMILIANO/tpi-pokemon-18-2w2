package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class StatusEffectResult {

    PokemonCard pokemon;
    StatusEffectEnum effect;
    int damageCountersAdded;
    CoinResultEnum coinFlipResult;
    boolean wasRemoved;

    public static StatusEffectResult damage(PokemonCard p, StatusEffectEnum e, int counters) {
        return builder().pokemon(p).effect(e).damageCountersAdded(counters).build();
    }

    public static StatusEffectResult flip(PokemonCard p, StatusEffectEnum e,
                                          int counters, CoinResultEnum coin) {
        return builder().pokemon(p).effect(e)
                .damageCountersAdded(counters).coinFlipResult(coin).build();
    }

    public static StatusEffectResult cured(PokemonCard p, StatusEffectEnum e) {
        return builder().pokemon(p).effect(e).wasRemoved(true).build();
    }
}
