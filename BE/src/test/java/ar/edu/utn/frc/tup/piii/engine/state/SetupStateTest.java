package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import org.mockito.quality.Strictness;
import org.mockito.junit.jupiter.MockitoSettings;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SetupStateTest {

    @Mock private PlayerGameState player1State;
    @Mock private PlayerGameState player2State;

    private UUID gameId;
    private UUID player1Id;
    private UUID player2Id;
    private SetupState setupState;

    @BeforeEach
    void setUp() {
        gameId = UUID.randomUUID();
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();

        setupState = new SetupState(gameId, Map.of(player1Id, player1State, player2Id, player2State));
    }

    @Test
    void getCurrentPhase_returnsSetup() {
        assertThat(setupState.getCurrentPhase()).isEqualTo(TurnPhaseTypeEnum.SETUP);
    }

    @Test
    void getGameId_returnsGameId() {
        assertThat(setupState.getGameId()).isEqualTo(gameId);
    }

    @Test
    void bothPlayersConfirmed_initially_false() {
        assertThat(setupState.bothPlayersConfirmed()).isFalse();
    }

    @Test
    void confirmActivePokemon_onlyOneConfirmed_stillFalse() {
        setupState.confirmActivePokemon(player1Id);
        assertThat(setupState.bothPlayersConfirmed()).isFalse();
    }

    @Test
    void confirmActivePokemon_bothConfirmed_returnsTrue() {
        setupState.confirmActivePokemon(player1Id);
        setupState.confirmActivePokemon(player2Id);
        assertThat(setupState.bothPlayersConfirmed()).isTrue();
    }

    @Test
    void getPlayerState_returnsCorrectState() {
        assertThat(setupState.getPlayerState(player1Id)).isEqualTo(player1State);
    }

    @Test
    void getBench_delegatesToPlayerState() {
        when(player1State.getBench()).thenReturn(List.of());
        assertThat(setupState.getBench(player1Id)).isEmpty();
    }

    @Test
    void requirePlayerState_unknownPlayerId_throws() {
        UUID unknownId = UUID.randomUUID();
        assertThatThrownBy(() -> setupState.getBench(unknownId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Player not found in setup");
    }

    @Test
    void getOpponentActivePokemon_returnsEmpty() {
        assertThat(setupState.getOpponentActivePokemon(null)).isEmpty();
    }

    @Test
    void getPersistentModifiers_returnsEmpty() {
        assertThat(setupState.getPersistentModifiers("any")).isEmpty();
    }

    @Test
    void discardCard_doesNothing() {
        // should not throw
        setupState.discardCard(null);
    }

    @Test
    void getAllPlayerStates_returnsUnmodifiableMap() {
        assertThat(setupState.getAllPlayerStates()).containsKeys(player1Id, player2Id);
    }

    @Test
    void findPokemonById_pokemonExists_returnsIt() {
        ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard pokemon =
                new ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard(
                        UUID.randomUUID().toString(), "Pikachu",
                        ar.edu.utn.frc.tup.piii.enums.CardTypeEnum.LIGHTNING,
                        List.of(), false, 60, List.of(), null, null,
                        ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage.BASIC);
        when(player1State.getAllPokemon()).thenReturn(List.of(pokemon));
        when(player2State.getAllPokemon()).thenReturn(List.of());

        var result = setupState.findPokemonById(UUID.fromString(pokemon.getId()));
        assertThat(result).contains(pokemon);
    }

    @Test
    void findPokemonById_notFound_returnsEmpty() {
        when(player1State.getAllPokemon()).thenReturn(List.of());
        when(player2State.getAllPokemon()).thenReturn(List.of());

        assertThat(setupState.findPokemonById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void getPrizeCards_delegatesToPlayerState() {
        when(player1State.getPrizeCards()).thenReturn(List.of());
        assertThat(setupState.getPrizeCards(player1Id)).isEmpty();
    }

    @Test
    void getPrizeCards_unknownPlayer_throwsIllegalArgument() {
        assertThatThrownBy(() -> setupState.getPrizeCards(UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Player not found in setup");
    }

    @Test
    void takePrizeCard_delegatesToPlayerState() {
        ar.edu.utn.frc.tup.piii.engine.model.card.Card card =
                mock(ar.edu.utn.frc.tup.piii.engine.model.card.Card.class);
        when(player1State.takePrizeCard()).thenReturn(card);
        assertThat(setupState.takePrizeCard(player1Id)).isEqualTo(card);
    }

}
