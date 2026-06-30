package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MulliganCheckerTest {

    @Mock
    private EventStoreService eventStore;

    private MulliganChecker checker;

    @BeforeEach
    void setUp() {
        checker = new MulliganChecker(eventStore);
    }

    private PokemonCard basicPokemon() {
        return new PokemonCard("p1", "Pikachu", CardTypeEnum.LIGHTNING, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    private PokemonCard stage1Pokemon() {
        return new PokemonCard("p2", "Raichu", CardTypeEnum.LIGHTNING, List.of(), false,
                90, List.of(), null, null, PokemonStage.STAGE_1);
    }

    private EnergyCard energyCard() {
        return new EnergyCard("e1", "Lightning Energy", List.of(), false,
                EnergyTypeEnum.LIGHTNING, List.of(EnergyTypeEnum.LIGHTNING), true);
    }

    @Test
    void hasBasicPokemon_withBasic_returnsTrue() {
        List<Card> hand = List.of(basicPokemon(), energyCard());
        assertThat(checker.hasBasicPokemon(hand)).isTrue();
    }

    @Test
    void hasBasicPokemon_onlyStage1_returnsFalse() {
        List<Card> hand = List.of(stage1Pokemon(), energyCard());
        assertThat(checker.hasBasicPokemon(hand)).isFalse();
    }

    @Test
    void hasBasicPokemon_emptyHand_returnsFalse() {
        assertThat(checker.hasBasicPokemon(List.of())).isFalse();
    }

    @Test
    void hasBasicPokemon_onlyEnergy_returnsFalse() {
        List<Card> hand = List.of(energyCard());
        assertThat(checker.hasBasicPokemon(hand)).isFalse();
    }

    @Test
    void isMulliganRequired_noBasic_returnsTrue() {
        List<Card> hand = List.of(energyCard());
        assertThat(checker.isMulliganRequired(hand)).isTrue();
    }

    @Test
    void isMulliganRequired_withBasic_returnsFalse() {
        List<Card> hand = List.of(basicPokemon());
        assertThat(checker.isMulliganRequired(hand)).isFalse();
    }

    @Test
    void calculateMulliganCount_returnsMax() {
        assertThat(checker.calculateMulliganCount()).isEqualTo(MulliganChecker.MAX_MULLIGANS);
    }

    @Test
    void hasExceededLimit_atLimit_returnsTrue() {
        assertThat(checker.hasExceededLimit(MulliganChecker.MAX_MULLIGANS)).isTrue();
    }

    @Test
    void hasExceededLimit_belowLimit_returnsFalse() {
        assertThat(checker.hasExceededLimit(MulliganChecker.MAX_MULLIGANS - 1)).isFalse();
    }

    @Test
    void hasExceededLimit_aboveLimit_returnsTrue() {
        assertThat(checker.hasExceededLimit(MulliganChecker.MAX_MULLIGANS + 1)).isTrue();
    }

    @Test
    void opponentBonusCards_negativeCount_throwsException() {
        assertThatThrownBy(() -> checker.opponentBonusCards(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mulliganCount must be >= 0");
    }

    @Test
    void opponentBonusCards_zeroCount_returnsEmpty() {
        assertThat(checker.opponentBonusCards(0)).isEmpty();
    }

    @Test
    void opponentBonusCards_positiveCount_returnsEmpty() {
        assertThat(checker.opponentBonusCards(3)).isEmpty();
    }

    @Test
    void auditMulligan_callsEventStore() {
        when(eventStore.appendEvent(any(), any(), any())).thenReturn(null);
        UUID gameId = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        checker.auditMulligan(gameId, playerId, 1, 7, true);
        // no exception means success
    }
}
