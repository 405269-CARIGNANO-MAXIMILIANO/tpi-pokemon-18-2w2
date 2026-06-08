package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.VictoryReasonEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class VictoryConditionChecker {

    private final EventStoreService eventStore;

    private static final int POINTS_TO_WIN = 3;

    public Optional<VictoryResult> check(
            int player1Points, int player2Points,
            boolean player1HasNoBench, boolean player2HasNoBench,
            boolean currentPlayerDeckEmpty,
            List<Card> player1PrizeCards, List<Card> player2PrizeCards,
            UUID gameId, UUID player1Id, UUID player2Id) {

        if (player1Points >= POINTS_TO_WIN) {
            return Optional.of(buildVictory(player1Id, player2Id,
                VictoryReasonEnum.POINTS, player1Points + " puntos acumulados", gameId));
        }
        if (player2Points >= POINTS_TO_WIN) {
            return Optional.of(buildVictory(player2Id, player1Id,
                VictoryReasonEnum.POINTS, player2Points + " puntos acumulados", gameId));
        }

        if (player1PrizeCards.isEmpty()) {
            return Optional.of(buildVictory(player1Id, player2Id,
                VictoryReasonEnum.PRIZE_CARDS, "Tomó su última carta de Premio", gameId));
        }
        if (player2PrizeCards.isEmpty()) {
            return Optional.of(buildVictory(player2Id, player1Id,
                VictoryReasonEnum.PRIZE_CARDS, "Tomó su última carta de Premio", gameId));
        }

        if (player2HasNoBench) {
            return Optional.of(buildVictory(player1Id, player2Id,
                VictoryReasonEnum.NO_POKEMON, "Oponente sin Pokémon en campo", gameId));
        }
        if (player1HasNoBench) {
            return Optional.of(buildVictory(player2Id, player1Id,
                VictoryReasonEnum.NO_POKEMON, "Oponente sin Pokémon en campo", gameId));
        }

        if (currentPlayerDeckEmpty) {
            return Optional.of(buildVictory(player2Id, player1Id,
                VictoryReasonEnum.EMPTY_DECK, "Mazo vacío al intentar robar", gameId));
        }

        return Optional.empty();
    }

    public boolean isSuddenDeath(
            int player1Points, int player2Points,
            boolean player1HasNoBench, boolean player2HasNoBench,
            List<Card> player1PrizeCards, List<Card> player2PrizeCards) {

        int winConditionsP1 = countWinConditions(
            player1Points, !player2HasNoBench, player2PrizeCards.isEmpty());
        int winConditionsP2 = countWinConditions(
            player2Points, !player1HasNoBench, player1PrizeCards.isEmpty());

        return winConditionsP1 >= 1 && winConditionsP2 >= 1;
    }

    public int calculatePoints(PokemonCard defeated) {
        if (defeated.isMega()) return 3;
        if (defeated.isEx())   return 2;
        return 1;
    }

    private VictoryResult buildVictory(UUID winnerId, UUID loserId,
                                        VictoryReasonEnum reason, String detail, UUID gameId) {
        VictoryResult result = VictoryResult.builder()
            .winnerId(winnerId)
            .loserId(loserId)
            .reason(reason)
            .detail(detail)
            .build();

        eventStore.appendEvent(gameId, EventTypeEnum.VICTORY_DECLARED, result);

        log.info("Victoria detectada — ganador: {}, razón: {}, detalle: {}",
            winnerId, reason, detail);

        return result;
    }

    private int countWinConditions(int points, boolean opponentHasPokemon, boolean opponentPrizesEmpty) {
        int count = 0;
        if (points >= POINTS_TO_WIN) count++;
        if (!opponentHasPokemon)      count++;
        if (opponentPrizesEmpty)      count++;
        return count;
    }
}
