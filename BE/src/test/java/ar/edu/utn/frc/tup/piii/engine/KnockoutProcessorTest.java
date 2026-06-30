package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.KnockoutResult;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.VictoryReasonEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KnockoutProcessorTest {

    @Mock private VictoryConditionChecker victoryChecker;
    @Mock private EventStoreService eventStore;
    @Mock private ApplicationEventPublisher missionEventPublisher;
    @InjectMocks private KnockoutProcessor knockoutProcessor;

    private UUID gameId;
    private UUID ownerId;
    private UUID opponentId;
    private PokemonCard defeated;
    private PlayerGameState ownerState;
    private PlayerGameState opponentState;

    @BeforeEach
    void setUp() {
        gameId = UUID.randomUUID();
        ownerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();

        defeated = new PokemonCard("pok1", "Pikachu", CardTypeEnum.LIGHTNING,
                List.of(), false, 60, List.of(), null, null, PokemonStage.BASIC);

        // Add one prize card to the opponent's deck so process() can take it
        PokemonCard prizeCard = new PokemonCard("prize1", "Prize", CardTypeEnum.LIGHTNING,
                List.of(), false, 10, List.of(), null, null, PokemonStage.BASIC);
        ownerState = new PlayerGameState(ownerId, new ArrayList<>());
        opponentState = new PlayerGameState(opponentId, new ArrayList<>(List.of(prizeCard)));
        opponentState.setupPrizeCards(1); // move 1 card from deck to prizeCards
    }

    private ActiveState createActiveState() {
        Map<UUID, PlayerGameState> states = new HashMap<>();
        states.put(ownerId, ownerState);
        states.put(opponentId, opponentState);
        ActiveState state = new ActiveState(gameId, states, ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum.ATTACK);
        state.setCurrentTurnPlayerId(opponentId);
        return state;
    }

    @Test
    void isKnockedOut_WhenEffectiveHpZero_ShouldReturnTrue() {
        defeated.addDamageCounters(defeated.getHp() / 10); // add enough to exceed HP
        // Simulate KO: 60 hp, 6 damage counters = 60 damage
        PokemonCard pok = new PokemonCard("p", "Char", CardTypeEnum.FIRE,
                List.of(), false, 60, List.of(), null, null, PokemonStage.BASIC);
        pok.addDamageCounters(6); // 60 damage = 0 effective HP
        assertTrue(knockoutProcessor.isKnockedOut(pok));
    }

    @Test
    void isKnockedOut_WhenEffectiveHpPositive_ShouldReturnFalse() {
        assertFalse(knockoutProcessor.isKnockedOut(defeated));
    }

    @Test
    void grantPrizeCards_RegularPokemon_ShouldGrant1() {
        ActiveState mockState = mock(ActiveState.class);
        var prize = mock(ar.edu.utn.frc.tup.piii.engine.model.card.Card.class);
        when(mockState.takePrizeCard(opponentId)).thenReturn(prize);

        int granted = knockoutProcessor.grantPrizeCards(opponentId, defeated, mockState);
        assertEquals(1, granted);
        verify(mockState, times(1)).takePrizeCard(opponentId);
    }

    @Test
    void grantPrizeCards_ExPokemon_ShouldGrant2() {
        PokemonCard exPokemon = new PokemonCard("ex1", "PikachuEx", CardTypeEnum.LIGHTNING,
                List.of(), false, 120, List.of(), null, null, PokemonStage.BASIC, true, false);
        ActiveState mockState = mock(ActiveState.class);
        var prize = mock(ar.edu.utn.frc.tup.piii.engine.model.card.Card.class);
        when(mockState.takePrizeCard(opponentId)).thenReturn(prize);

        int granted = knockoutProcessor.grantPrizeCards(opponentId, exPokemon, mockState);
        assertEquals(2, granted);
        verify(mockState, times(2)).takePrizeCard(opponentId);
    }

    @Test
    void discardAttachedCards_ShouldCallDiscardForEachEnergy() {
        EnergyCard e1 = new EnergyCard("e1", "E1", List.of(), false,
                EnergyTypeEnum.LIGHTNING, List.of(EnergyTypeEnum.LIGHTNING), true);
        defeated.attachEnergy(e1);
        ActiveState mockState = mock(ActiveState.class);

        knockoutProcessor.discardAttachedCards(defeated, mockState);

        verify(mockState).discardCard(e1);
    }

    @Test
    void requireReplacement_WithBench_ShouldReturnTrue() {
        ActiveState state = createActiveState();
        PokemonCard bench = new PokemonCard("b1", "Bulb", CardTypeEnum.GRASS,
                List.of(), false, 60, List.of(), null, null, PokemonStage.BASIC);
        ownerState.addToHand(bench);
        ownerState.setActivePokemon(defeated);
        ownerState.addToBench(bench);

        assertTrue(knockoutProcessor.requireReplacement(ownerId, state));
    }

    @Test
    void requireReplacement_NoBench_ShouldReturnFalse() {
        ActiveState state = createActiveState();
        assertFalse(knockoutProcessor.requireReplacement(ownerId, state));
    }

    @Test
    void clearGame_ShouldRemoveKnockoutCount() {
        // Should not throw
        assertDoesNotThrow(() -> knockoutProcessor.clearGame(gameId));
    }

    @Test
    void process_FirstKnockout_ShouldPublishFirstKnockoutMission() {
        ActiveState state = createActiveState();
        // add active pokemon to owner
        ownerState.setActivePokemon(defeated);
        when(victoryChecker.check(anyInt(), anyInt(), anyBoolean(), anyBoolean(),
                anyBoolean(), any(), any(), any(), any(), any()))
                .thenReturn(Optional.empty());

        KnockoutResult result = knockoutProcessor.process(state, defeated, ownerId, opponentId, gameId);

        verify(missionEventPublisher, atLeastOnce()).publishEvent(any());
        assertNotNull(result);
        assertFalse(result.isGameEnded());
    }

    @Test
    void process_WithVictory_ShouldReturnGameEnded() {
        ActiveState state = createActiveState();
        ownerState.setActivePokemon(defeated);
        VictoryResult victory = VictoryResult.builder()
                .winnerId(opponentId).loserId(ownerId)
                .reason(VictoryReasonEnum.NO_POKEMON).detail("No pokemon").build();
        when(victoryChecker.check(anyInt(), anyInt(), anyBoolean(), anyBoolean(),
                anyBoolean(), any(), any(), any(), any(), any()))
                .thenReturn(Optional.of(victory));

        KnockoutResult result = knockoutProcessor.process(state, defeated, ownerId, opponentId, gameId);

        assertTrue(result.isGameEnded());
        assertEquals(victory, result.getVictoryResult());
    }
}
