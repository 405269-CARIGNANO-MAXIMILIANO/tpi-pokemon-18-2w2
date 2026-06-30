package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class KnockoutResultTest {

    private PokemonCard buildPokemon() {
        return new PokemonCard("p1", "Pikachu", CardTypeEnum.LIGHTNING, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    @Test
    void builder_allFields() {
        UUID owner = UUID.randomUUID();
        UUID opponent = UUID.randomUUID();
        PokemonCard pokemon = buildPokemon();

        KnockoutResult result = KnockoutResult.builder()
                .defeatedPokemon(pokemon)
                .ownerId(owner)
                .opponentId(opponent)
                .prizeCardsGranted(2)
                .replacementRequired(true)
                .gameEnded(false)
                .victoryResult(null)
                .build();

        assertThat(result.getDefeatedPokemon()).isEqualTo(pokemon);
        assertThat(result.getOwnerId()).isEqualTo(owner);
        assertThat(result.getOpponentId()).isEqualTo(opponent);
        assertThat(result.getPrizeCardsGranted()).isEqualTo(2);
        assertThat(result.isReplacementRequired()).isTrue();
        assertThat(result.isGameEnded()).isFalse();
        assertThat(result.getVictoryResult()).isNull();
    }

    @Test
    void equals_sameFields_areEqual() {
        UUID owner = UUID.randomUUID();
        UUID opponent = UUID.randomUUID();
        PokemonCard pokemon = buildPokemon();

        KnockoutResult r1 = KnockoutResult.builder()
                .defeatedPokemon(pokemon)
                .ownerId(owner)
                .opponentId(opponent)
                .prizeCardsGranted(1)
                .replacementRequired(false)
                .gameEnded(true)
                .build();

        KnockoutResult r2 = KnockoutResult.builder()
                .defeatedPokemon(pokemon)
                .ownerId(owner)
                .opponentId(opponent)
                .prizeCardsGranted(1)
                .replacementRequired(false)
                .gameEnded(true)
                .build();

        assertThat(r1).isEqualTo(r2);
        assertThat(r1.hashCode()).isEqualTo(r2.hashCode());
    }

    @Test
    void equals_differentPrizeCards_notEqual() {
        UUID owner = UUID.randomUUID();
        PokemonCard pokemon = buildPokemon();

        KnockoutResult r1 = KnockoutResult.builder()
                .defeatedPokemon(pokemon).ownerId(owner).prizeCardsGranted(1).build();
        KnockoutResult r2 = KnockoutResult.builder()
                .defeatedPokemon(pokemon).ownerId(owner).prizeCardsGranted(2).build();

        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_differentReplacementRequired_notEqual() {
        UUID owner = UUID.randomUUID();
        PokemonCard pokemon = buildPokemon();

        KnockoutResult r1 = KnockoutResult.builder()
                .defeatedPokemon(pokemon).ownerId(owner).replacementRequired(true).build();
        KnockoutResult r2 = KnockoutResult.builder()
                .defeatedPokemon(pokemon).ownerId(owner).replacementRequired(false).build();

        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_differentGameEnded_notEqual() {
        UUID owner = UUID.randomUUID();
        PokemonCard pokemon = buildPokemon();

        KnockoutResult r1 = KnockoutResult.builder()
                .defeatedPokemon(pokemon).ownerId(owner).gameEnded(true).build();
        KnockoutResult r2 = KnockoutResult.builder()
                .defeatedPokemon(pokemon).ownerId(owner).gameEnded(false).build();

        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_null_notEqual() {
        KnockoutResult r = KnockoutResult.builder().prizeCardsGranted(1).build();
        assertThat(r).isNotEqualTo(null);
    }

    @Test
    void equals_differentClass_notEqual() {
        KnockoutResult r = KnockoutResult.builder().prizeCardsGranted(1).build();
        assertThat(r).isNotEqualTo("not a KnockoutResult");
    }

    @Test
    void toString_containsFieldValues() {
        UUID owner = UUID.randomUUID();
        KnockoutResult r = KnockoutResult.builder()
                .ownerId(owner)
                .prizeCardsGranted(2)
                .gameEnded(true)
                .build();

        String str = r.toString();
        assertThat(str).contains("prizeCardsGranted=2");
        assertThat(str).contains("gameEnded=true");
    }

    @Test
    void builder_defaults_booleansFalse() {
        KnockoutResult r = KnockoutResult.builder().prizeCardsGranted(0).build();
        assertThat(r.isReplacementRequired()).isFalse();
        assertThat(r.isGameEnded()).isFalse();
        assertThat(r.getDefeatedPokemon()).isNull();
        assertThat(r.getOwnerId()).isNull();
        assertThat(r.getOpponentId()).isNull();
        assertThat(r.getVictoryResult()).isNull();
    }

    @Test
    void equals_sameInstance_isEqual() {
        KnockoutResult r = KnockoutResult.builder().prizeCardsGranted(1).build();
        assertThat(r).isEqualTo(r);
    }

    @Test
    void equals_differentOwnerId_notEqual() {
        KnockoutResult r1 = KnockoutResult.builder().ownerId(UUID.randomUUID()).build();
        KnockoutResult r2 = KnockoutResult.builder().ownerId(UUID.randomUUID()).build();
        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_differentOpponentId_notEqual() {
        UUID owner = UUID.randomUUID();
        KnockoutResult r1 = KnockoutResult.builder().ownerId(owner).opponentId(UUID.randomUUID()).build();
        KnockoutResult r2 = KnockoutResult.builder().ownerId(owner).opponentId(UUID.randomUUID()).build();
        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_differentDefeatedPokemon_notEqual() {
        PokemonCard p1 = buildPokemon();
        PokemonCard p2 = new PokemonCard("p2", "Raichu", CardTypeEnum.LIGHTNING, List.of(), false,
                90, List.of(), null, null, PokemonStage.STAGE_1);

        KnockoutResult r1 = KnockoutResult.builder().defeatedPokemon(p1).build();
        KnockoutResult r2 = KnockoutResult.builder().defeatedPokemon(p2).build();

        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_differentVictoryResult_notEqual() {
        VictoryResult vr1 = VictoryResult.builder().detail("v1").build();
        VictoryResult vr2 = VictoryResult.builder().detail("v2").build();

        KnockoutResult r1 = KnockoutResult.builder().victoryResult(vr1).build();
        KnockoutResult r2 = KnockoutResult.builder().victoryResult(vr2).build();

        assertThat(r1).isNotEqualTo(r2);
    }
}
