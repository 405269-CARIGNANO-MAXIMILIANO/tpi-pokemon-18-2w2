package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.turn.TurnPhase;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class GameModelTest {

    @Mock private TurnPhase turnPhase;
    @Mock private GameState gameState;

    private UUID gameId;
    private UUID player1Id;
    private UUID player2Id;
    private PlayerEntity player1;
    private PlayerEntity player2;
    private Game game;

    @BeforeEach
    void setUp() {
        gameId = UUID.randomUUID();
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        player1 = PlayerEntity.builder().id(player1Id).username("ash").build();
        player2 = PlayerEntity.builder().id(player2Id).username("misty").build();

        Map<UUID, PlayerEntity> players = new HashMap<>();
        players.put(player1Id, player1);
        players.put(player2Id, player2);

        game = new Game(gameId, players, player1Id, turnPhase, gameState);
    }

    @Test
    void constructor_nullGameId_throws() {
        assertThatThrownBy(() -> new Game(null, Map.of(), player1Id, turnPhase, gameState))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void constructor_nullPlayers_throws() {
        assertThatThrownBy(() -> new Game(gameId, null, player1Id, turnPhase, gameState))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void constructor_nullCurrentTurnPlayerId_throws() {
        assertThatThrownBy(() -> new Game(gameId, Map.of(), null, turnPhase, gameState))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void getCurrentPlayer_returnsCurrentPlayer() {
        assertThat(game.getCurrentPlayer()).isEqualTo(player1);
    }

    @Test
    void getOpponentPlayer_returnsOpponent() {
        assertThat(game.getOpponentPlayer()).isEqualTo(player2);
    }

    @Test
    void getOpponentPlayer_singlePlayer_throws() {
        Map<UUID, PlayerEntity> single = Map.of(player1Id, player1);
        Game g = new Game(gameId, single, player1Id, turnPhase, gameState);
        assertThatThrownBy(g::getOpponentPlayer).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void switchTurn_switchesToOpponent() {
        game.switchTurn();
        assertThat(game.getCurrentTurnPlayerId()).isEqualTo(player2Id);
        assertThat(game.getTurnNumber()).isEqualTo(2);
    }

    @Test
    void addToBattleLog_nullAction_throws() {
        assertThatThrownBy(() -> game.addToBattleLog(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void addToBattleLog_addsEntry() {
        game.addToBattleLog("Ash attacked!");
        assertThat(game.getBattleLog()).containsExactly("Ash attacked!");
    }

    @Test
    void endGame_setsWinnerId() {
        game.endGame(player1Id);
        assertThat(game.getWinnerId()).isEqualTo(player1Id);
    }

    @Test
    void setTurnPhase_null_throws() {
        assertThatThrownBy(() -> game.setTurnPhase(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void setGameState_null_throws() {
        assertThatThrownBy(() -> game.setGameState(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void getGameId_returnsCorrectId() {
        assertThat(game.getGameId()).isEqualTo(gameId);
    }
}
