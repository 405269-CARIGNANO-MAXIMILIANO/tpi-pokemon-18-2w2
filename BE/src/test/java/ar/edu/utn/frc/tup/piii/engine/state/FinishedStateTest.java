package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests for FinishedState — covers all branches.
 */
class FinishedStateTest {

    private UUID winnerId;
    private FinishedState state;

    @BeforeEach
    void setUp() {
        winnerId = UUID.randomUUID();
        state = new FinishedState(winnerId);
    }

    private PokemonCard buildPokemon() {
        return new PokemonCard("p1", "Pikachu", CardTypeEnum.LIGHTNING, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    @Test
    void getWinnerId_returnsWinnerId() {
        assertThat(state.getWinnerId()).isEqualTo(winnerId);
    }

    @Test
    void getCurrentPhase_returnsGameOver() {
        assertThat(state.getCurrentPhase()).isEqualTo(TurnPhaseTypeEnum.GAME_OVER);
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
                .hasMessageContaining("already finished");
    }

    @Test
    void discardCard_throwsUnsupportedOperation() {
        assertThatThrownBy(() -> state.discardCard(null))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("already finished");
    }
}
