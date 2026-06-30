package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.VictoryReasonEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VictoryConditionCheckerTest {

    @Mock private EventStoreService eventStore;
    @InjectMocks private VictoryConditionChecker checker;

    private UUID p1;
    private UUID p2;
    private UUID gameId;
    private List<Card> fullPrizes;
    private List<Card> emptyPrizes;

    @BeforeEach
    void setUp() {
        p1 = UUID.randomUUID();
        p2 = UUID.randomUUID();
        gameId = UUID.randomUUID();
        fullPrizes = List.of(mock(Card.class));
        emptyPrizes = List.of();
    }

    @Test
    void check_NoCondition_ShouldReturnEmpty() {
        Optional<VictoryResult> result = checker.check(0, 0, false, false, false,
                fullPrizes, fullPrizes, gameId, p1, p2);
        assertTrue(result.isEmpty());
    }

    @Test
    void check_Player1ReachesPoints_ShouldWin() {
        Optional<VictoryResult> result = checker.check(3, 0, false, false, false,
                fullPrizes, fullPrizes, gameId, p1, p2);
        assertTrue(result.isPresent());
        assertEquals(p1, result.get().getWinnerId());
        assertEquals(VictoryReasonEnum.POINTS, result.get().getReason());
    }

    @Test
    void check_Player2ReachesPoints_ShouldWin() {
        Optional<VictoryResult> result = checker.check(0, 3, false, false, false,
                fullPrizes, fullPrizes, gameId, p1, p2);
        assertTrue(result.isPresent());
        assertEquals(p2, result.get().getWinnerId());
    }

    @Test
    void check_Player1TakesAllPrizes_ShouldWin() {
        Optional<VictoryResult> result = checker.check(0, 0, false, false, false,
                emptyPrizes, fullPrizes, gameId, p1, p2);
        assertTrue(result.isPresent());
        assertEquals(p1, result.get().getWinnerId());
        assertEquals(VictoryReasonEnum.PRIZE_CARDS, result.get().getReason());
    }

    @Test
    void check_Player2TakesAllPrizes_ShouldWin() {
        Optional<VictoryResult> result = checker.check(0, 0, false, false, false,
                fullPrizes, emptyPrizes, gameId, p1, p2);
        assertTrue(result.isPresent());
        assertEquals(p2, result.get().getWinnerId());
    }

    @Test
    void check_Player2HasNoPokemon_Player1Wins() {
        Optional<VictoryResult> result = checker.check(0, 0, false, true, false,
                fullPrizes, fullPrizes, gameId, p1, p2);
        assertTrue(result.isPresent());
        assertEquals(p1, result.get().getWinnerId());
        assertEquals(VictoryReasonEnum.NO_POKEMON, result.get().getReason());
    }

    @Test
    void check_Player1HasNoPokemon_Player2Wins() {
        Optional<VictoryResult> result = checker.check(0, 0, true, false, false,
                fullPrizes, fullPrizes, gameId, p1, p2);
        assertTrue(result.isPresent());
        assertEquals(p2, result.get().getWinnerId());
    }

    @Test
    void check_CurrentPlayerDeckEmpty_Player2Wins() {
        Optional<VictoryResult> result = checker.check(0, 0, false, false, true,
                fullPrizes, fullPrizes, gameId, p1, p2);
        assertTrue(result.isPresent());
        assertEquals(p2, result.get().getWinnerId());
        assertEquals(VictoryReasonEnum.EMPTY_DECK, result.get().getReason());
    }

    @Test
    void calculatePoints_Regular_ShouldReturn1() {
        PokemonCard regular = new PokemonCard("1", "Pikachu", CardTypeEnum.LIGHTNING,
                List.of(), false, 60, List.of(), null, null, PokemonStage.BASIC);
        assertEquals(1, checker.calculatePoints(regular));
    }

    @Test
    void calculatePoints_Ex_ShouldReturn2() {
        PokemonCard ex = new PokemonCard("1", "PikachuEx", CardTypeEnum.LIGHTNING,
                List.of(), false, 120, List.of(), null, null, PokemonStage.BASIC, true, false);
        assertEquals(2, checker.calculatePoints(ex));
    }

    @Test
    void calculatePoints_Mega_ShouldReturn3() {
        PokemonCard mega = new PokemonCard("1", "MegaPikachu", CardTypeEnum.LIGHTNING,
                List.of(), false, 220, List.of(), null, null, PokemonStage.BASIC, false, true);
        assertEquals(3, checker.calculatePoints(mega));
    }

    @Test
    void isSuddenDeath_BothHaveOneCondition_ShouldReturnTrue() {
        // p1 has points >= 3, p2 also has one condition
        boolean result = checker.isSuddenDeath(3, 3, false, false, fullPrizes, fullPrizes);
        assertTrue(result);
    }

    @Test
    void isSuddenDeath_OnlyOnePlayerHasCondition_ShouldReturnFalse() {
        boolean result = checker.isSuddenDeath(3, 0, false, false, fullPrizes, fullPrizes);
        assertFalse(result);
    }
}
