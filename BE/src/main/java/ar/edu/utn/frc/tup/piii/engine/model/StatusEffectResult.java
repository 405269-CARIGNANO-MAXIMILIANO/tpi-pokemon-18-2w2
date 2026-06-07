package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.engine.coin.CoinResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class StatusEffectResult {

    PokemonCard pokemon;
    StatusEffect effect;
    int damageCountersAdded;
    CoinResult coinFlipResult;
    boolean wasRemoved;

    public static StatusEffectResult damage(PokemonCard p, StatusEffect e, int counters) {
        return builder().pokemon(p).effect(e).damageCountersAdded(counters).build();
    }

    public static StatusEffectResult flip(PokemonCard p, StatusEffect e,
                                          int counters, CoinResult coin) {
        return builder().pokemon(p).effect(e)
                .damageCountersAdded(counters).coinFlipResult(coin).build();
    }

    public static StatusEffectResult cured(PokemonCard p, StatusEffect e) {
        return builder().pokemon(p).effect(e).wasRemoved(true).build();
    }
}
