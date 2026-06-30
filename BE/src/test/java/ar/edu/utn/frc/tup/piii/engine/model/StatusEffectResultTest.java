package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StatusEffectResultTest {

    private PokemonCard buildPokemon(String name) {
        return new PokemonCard("p1", name, CardTypeEnum.FIRE, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    @Test
    void staticFactory_damage() {
        PokemonCard pokemon = buildPokemon("Charmander");
        StatusEffectResult result = StatusEffectResult.damage(pokemon, StatusEffectEnum.BURNED, 3);

        assertThat(result.getPokemon()).isEqualTo(pokemon);
        assertThat(result.getEffect()).isEqualTo(StatusEffectEnum.BURNED);
        assertThat(result.getDamageCountersAdded()).isEqualTo(3);
        assertThat(result.getCoinFlipResult()).isNull();
        assertThat(result.isWasRemoved()).isFalse();
    }

    @Test
    void staticFactory_flip() {
        PokemonCard pokemon = buildPokemon("Pikachu");
        StatusEffectResult result = StatusEffectResult.flip(pokemon, StatusEffectEnum.ASLEEP, 1, CoinResultEnum.TAILS);

        assertThat(result.getPokemon()).isEqualTo(pokemon);
        assertThat(result.getEffect()).isEqualTo(StatusEffectEnum.ASLEEP);
        assertThat(result.getDamageCountersAdded()).isEqualTo(1);
        assertThat(result.getCoinFlipResult()).isEqualTo(CoinResultEnum.TAILS);
        assertThat(result.isWasRemoved()).isFalse();
    }

    @Test
    void staticFactory_cured() {
        PokemonCard pokemon = buildPokemon("Bulbasaur");
        StatusEffectResult result = StatusEffectResult.cured(pokemon, StatusEffectEnum.POISONED);

        assertThat(result.getPokemon()).isEqualTo(pokemon);
        assertThat(result.getEffect()).isEqualTo(StatusEffectEnum.POISONED);
        assertThat(result.isWasRemoved()).isTrue();
        assertThat(result.getDamageCountersAdded()).isEqualTo(0);
        assertThat(result.getCoinFlipResult()).isNull();
    }

    @Test
    void builder_allFields() {
        PokemonCard pokemon = buildPokemon("Squirtle");
        StatusEffectResult result = StatusEffectResult.builder()
                .pokemon(pokemon)
                .effect(StatusEffectEnum.CONFUSED)
                .damageCountersAdded(2)
                .coinFlipResult(CoinResultEnum.HEADS)
                .wasRemoved(true)
                .build();

        assertThat(result.getPokemon()).isEqualTo(pokemon);
        assertThat(result.getEffect()).isEqualTo(StatusEffectEnum.CONFUSED);
        assertThat(result.getDamageCountersAdded()).isEqualTo(2);
        assertThat(result.getCoinFlipResult()).isEqualTo(CoinResultEnum.HEADS);
        assertThat(result.isWasRemoved()).isTrue();
    }

    @Test
    void equals_sameFields_areEqual() {
        PokemonCard pokemon = buildPokemon("Jigglypuff");
        StatusEffectResult r1 = StatusEffectResult.damage(pokemon, StatusEffectEnum.BURNED, 1);
        StatusEffectResult r2 = StatusEffectResult.damage(pokemon, StatusEffectEnum.BURNED, 1);
        assertThat(r1).isEqualTo(r2);
        assertThat(r1.hashCode()).isEqualTo(r2.hashCode());
    }

    @Test
    void equals_differentEffect_notEqual() {
        PokemonCard pokemon = buildPokemon("Jigglypuff");
        StatusEffectResult r1 = StatusEffectResult.damage(pokemon, StatusEffectEnum.BURNED, 1);
        StatusEffectResult r2 = StatusEffectResult.damage(pokemon, StatusEffectEnum.POISONED, 1);
        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_differentDamageCounters_notEqual() {
        PokemonCard pokemon = buildPokemon("Mewtwo");
        StatusEffectResult r1 = StatusEffectResult.damage(pokemon, StatusEffectEnum.BURNED, 1);
        StatusEffectResult r2 = StatusEffectResult.damage(pokemon, StatusEffectEnum.BURNED, 2);
        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_differentWasRemoved_notEqual() {
        PokemonCard pokemon = buildPokemon("Mewtwo");
        StatusEffectResult r1 = StatusEffectResult.cured(pokemon, StatusEffectEnum.POISONED);
        StatusEffectResult r2 = StatusEffectResult.damage(pokemon, StatusEffectEnum.POISONED, 0);
        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_differentCoinFlip_notEqual() {
        PokemonCard pokemon = buildPokemon("Gengar");
        StatusEffectResult r1 = StatusEffectResult.flip(pokemon, StatusEffectEnum.ASLEEP, 0, CoinResultEnum.HEADS);
        StatusEffectResult r2 = StatusEffectResult.flip(pokemon, StatusEffectEnum.ASLEEP, 0, CoinResultEnum.TAILS);
        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_null_notEqual() {
        StatusEffectResult r = StatusEffectResult.cured(buildPokemon("Test"), StatusEffectEnum.NONE);
        assertThat(r).isNotEqualTo(null);
    }

    @Test
    void equals_differentClass_notEqual() {
        StatusEffectResult r = StatusEffectResult.cured(buildPokemon("Test"), StatusEffectEnum.NONE);
        assertThat(r).isNotEqualTo("string");
    }

    @Test
    void equals_sameInstance_isEqual() {
        StatusEffectResult r = StatusEffectResult.cured(buildPokemon("Test"), StatusEffectEnum.NONE);
        assertThat(r).isEqualTo(r);
    }

    @Test
    void toString_containsFieldValues() {
        PokemonCard pokemon = buildPokemon("Charizard");
        StatusEffectResult r = StatusEffectResult.damage(pokemon, StatusEffectEnum.BURNED, 5);
        String str = r.toString();
        assertThat(str).contains("damageCountersAdded=5");
        assertThat(str).contains("BURNED");
    }

    @Test
    void flip_withHeads() {
        PokemonCard pokemon = buildPokemon("Snorlax");
        StatusEffectResult result = StatusEffectResult.flip(pokemon, StatusEffectEnum.PARALYZED, 0, CoinResultEnum.HEADS);
        assertThat(result.getCoinFlipResult()).isEqualTo(CoinResultEnum.HEADS);
    }
}
