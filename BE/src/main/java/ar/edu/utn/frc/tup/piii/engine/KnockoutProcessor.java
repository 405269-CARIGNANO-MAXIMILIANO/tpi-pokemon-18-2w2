package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.KnockoutResult;
import ar.edu.utn.frc.tup.piii.engine.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.observer.events.KnockoutEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.PrizeCardTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.events.MissionActionEvent;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class KnockoutProcessor {

    private final VictoryConditionChecker victoryChecker;
    private final EventStoreService eventStore;
    private final ApplicationEventPublisher missionEventPublisher;

    private final ConcurrentHashMap<UUID, Integer> knockoutsPerGame = new ConcurrentHashMap<>();

    public KnockoutResult process(GameState state, PokemonCard defeated, UUID ownerId, UUID opponentId, UUID gameId) {
        discardAttachedCards(defeated, state);

        int prizeCardsGranted = grantPrizeCards(opponentId, defeated, state);

        eventStore.appendEvent(gameId, EventTypeEnum.PRIZE_CARD_TAKEN,
                PrizeCardTakenEvent.builder()
                        .playerId(opponentId)
                        .prizeCardsTaken(prizeCardsGranted)
                        .prizeCardsRemaining(state.getPrizeCards(opponentId).size())
                        .build());

        // Discard the KO'd Active and leave the slot empty: the owner chooses the replacement
        // interactively (the AI promotes automatically via AiPlayerService). If the Bench is
        // empty the owner has no Pokémon left and loses.
        boolean replacementRequired = false;
        boolean ownerHasNoPokemon = false;
        if (state instanceof ActiveState active) {
            active.getPlayerState(ownerId).knockOutActive();
            replacementRequired = !state.getBench(ownerId).isEmpty();
            ownerHasNoPokemon = !replacementRequired;
        }

        Optional<VictoryResult> victory = victoryChecker.check(
                0, 0,
                false, ownerHasNoPokemon,
                false,
                state.getPrizeCards(opponentId),
                state.getPrizeCards(ownerId),
                gameId, opponentId, ownerId);

        eventStore.appendEvent(gameId, EventTypeEnum.KNOCKOUT_PROCESSED,
                KnockoutEvent.builder()
                        .knockedOutPokemonId(defeated.getId())
                        .knockedOutPokemonName(defeated.getName())
                        .ownerId(ownerId)
                        .prizeCardsTaken(prizeCardsGranted)
                        .build());

        int koCount = knockoutsPerGame.merge(gameId, 1, Integer::sum);
        if (koCount == 1) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, opponentId, MissionActionTypeEnum.FIRST_KNOCKOUT, 1));
        }
        missionEventPublisher.publishEvent(new MissionActionEvent(this, opponentId, MissionActionTypeEnum.KNOCKOUT, 1));

        log.info("KO procesado — Pokémon: {}, dueño: {}, premios: {}, requiere reemplazo: {}, fin: {}",
                defeated.getName(), ownerId, prizeCardsGranted,
                replacementRequired, victory.isPresent());

        return KnockoutResult.builder()
                .defeatedPokemon(defeated)
                .ownerId(ownerId)
                .opponentId(opponentId)
                .prizeCardsGranted(prizeCardsGranted)
                .replacementRequired(replacementRequired)
                .gameEnded(victory.isPresent())
                .victoryResult(victory.orElse(null))
                .build();
    }

    public boolean isKnockedOut(PokemonCard pokemon) {
        return pokemon.getEffectiveHp() <= 0;
    }

    public void discardAttachedCards(PokemonCard pokemon, GameState state) {
        pokemon.getAttachedEnergies().forEach(state::discardCard);
    }

    public int grantPrizeCards(UUID opponentId, PokemonCard defeated, GameState state) {
        int count = defeated.isEx() ? 2 : 1;
        for (int i = 0; i < count; i++) {
            state.takePrizeCard(opponentId);
        }
        return count;
    }

    public boolean requireReplacement(UUID ownerId, GameState state) {
        return !state.getBench(ownerId).isEmpty();
    }

    public void clearGame(UUID gameId) {
        knockoutsPerGame.remove(gameId);
    }
}
