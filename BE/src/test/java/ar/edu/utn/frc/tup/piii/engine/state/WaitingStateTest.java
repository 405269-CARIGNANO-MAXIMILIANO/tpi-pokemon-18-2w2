package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests for WaitingState — covers all branches (mostly UnsupportedOperationException paths).
 */
class WaitingStateTest {

    private WaitingState state;

    @BeforeEach
    void setUp() {
        state = new WaitingState();
    }

    private PokemonCard buildPokemon() {
        return new PokemonCard("p1", "Pikachu", CardTypeEnum.LIGHTNING, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    @Test
    void getCurrentPhase_returnsSetup() {
        assertThat(state.getCurrentPhase()).isEqualTo(TurnPhaseTypeEnum.SETUP);
    }

    @Test
    void findPokemonById_returnsEmpty() {
        assertThat(state.findPokemonById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void getOpponentActivePokemon_returnsEmpty() {
        assertThat(state.getOpponentActivePokemon(buildPokemon())).isEmpty();
    }

    @Test
    void getPersistentModifiers_returnsEmpty() {
        assertThat(state.getPersistentModifiers("any")).isEmpty();
    }

    @Test
    void getBench_returnsEmpty() {
        assertThat(state.getBench(UUID.randomUUID())).isEmpty();
    }

    @Test
    void getPrizeCards_returnsEmpty() {
        assertThat(state.getPrizeCards(UUID.randomUUID())).isEmpty();
    }

    @Test
    void takePrizeCard_throwsUnsupportedOperation() {
        assertThatThrownBy(() -> state.takePrizeCard(UUID.randomUUID()))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("waiting for game start");
    }

    @Test
    void discardCard_throwsUnsupportedOperation() {
        assertThatThrownBy(() -> state.discardCard(null))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("waiting for game start");
    }
}
