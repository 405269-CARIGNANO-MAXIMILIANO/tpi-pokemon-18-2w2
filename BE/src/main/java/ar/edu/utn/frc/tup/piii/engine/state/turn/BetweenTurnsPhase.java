package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.KnockoutProcessor;
import ar.edu.utn.frc.tup.piii.engine.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.model.KnockoutResult;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.StatusEffectResult;
import ar.edu.utn.frc.tup.piii.engine.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.observer.GameEventPublisherInterface;
import ar.edu.utn.frc.tup.piii.engine.observer.events.TurnPhaseEvent;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * PTCG-55 — Between-turns phase.
 *
 * All processing in this phase is automatic (no player input required).
 * Execution order (RF-01e):
 *   1. Process status effects on ALL active Pokémon (Poison, Burn, Sleep, Paralysis)
 *   2. Check if any active Pokémon is knocked out
 *   3. Evaluate victory conditions (KO, prize cards, deck-out)
 *   4. If victory → transition to GAME_OVER
 *   5. Otherwise → advance to the opponent's DRAW phase and switch current player
 *
 * No player actions are accepted — the phase exits automatically in onEnter.
 */
public class BetweenTurnsPhase extends BaseTurnPhase {

    private static final Logger log = LoggerFactory.getLogger(BetweenTurnsPhase.class);

    private final StatusEffectManagerService statusEffectManager;
    private final KnockoutProcessor knockoutProcessor;
    private final VictoryConditionChecker victoryConditionChecker;
    private final EventStoreService eventStore;
    private final GameEventPublisherInterface eventPublisher;

    /** Stores the next transition after onEnter's automatic processing. */
    private TurnPhaseTypeEnum pendingTransition = TurnPhaseTypeEnum.DRAW;

    public BetweenTurnsPhase(StatusEffectManagerService statusEffectManager,
                              KnockoutProcessor knockoutProcessor,
                              VictoryConditionChecker victoryConditionChecker,
                              EventStoreService eventStore,
                              GameEventPublisherInterface eventPublisher) {
        this.statusEffectManager = statusEffectManager;
        this.knockoutProcessor = knockoutProcessor;
        this.victoryConditionChecker = victoryConditionChecker;
        this.eventStore = eventStore;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Entry point — runs all automatic between-turn processing immediately.
     * Sets {@code pendingTransition} to GAME_OVER if a winner is found, DRAW otherwise.
     */
    @Override
    public void onEnter(GameState state) {
        super.onEnter(state);
        ActiveState active = requireActiveState(state);
        UUID currentPlayerId = active.getCurrentTurnPlayerId();

        eventPublisher.publish(new TurnPhaseEvent(
                active.getGameId(), currentPlayerId, TurnPhaseTypeEnum.BETWEEN_TURNS));

        // 1. Process status effects on all active Pokémon
        boolean anyKo = processAllStatusEffects(active);

        // 2. Check deck-out condition for the OPPONENT (would draw on next turn)
        UUID opponentId = active.getOpponentPlayerId(currentPlayerId);
        boolean opponentDeckEmpty = active.getDeckSize(opponentId) == 0;

        // 3. Evaluate victory conditions
        Optional<VictoryResult> victory = checkVictory(active, currentPlayerId, opponentId,
                opponentDeckEmpty);

        if (victory.isPresent()) {
            log.info("Victoria detectada en BETWEEN_TURNS — ganador: {}", victory.get().getWinnerId());
            pendingTransition = TurnPhaseTypeEnum.GAME_OVER;
        } else {
            // 4. Switch to the opponent's turn for DRAW phase
            active.setCurrentTurnPlayerId(opponentId);
            pendingTransition = TurnPhaseTypeEnum.DRAW;
            log.info("BETWEEN_TURNS completo — siguiente jugador: {}", opponentId);
        }
    }

    /**
     * Returns the transition determined during onEnter.
     * BetweenTurnsPhase has no player-driven actions; this is called by TurnManager
     * to resolve the automatic transition.
     */
    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        return PhaseResult.successWithTransition(pendingTransition);
    }

    @Override
    public Set<ActionTypeEnum> getValidActions(GameState state) {
        return Set.of();
    }

    @Override
    public TurnPhaseTypeEnum getPhaseType() {
        return TurnPhaseTypeEnum.BETWEEN_TURNS;
    }

    // ─── private ─────────────────────────────────────────────────────────────

    /**
     * Runs status-effect processing for every active Pokémon and handles KOs
     * that result from status damage (Poison, Burn). Returns true if any KO occurred.
     */
    private boolean processAllStatusEffects(ActiveState state) {
        boolean anyKo = false;
        for (Map.Entry<UUID, PlayerGameState> entry : state.getAllPlayerStates().entrySet()) {
            UUID ownerId = entry.getKey();
            PlayerGameState ps = entry.getValue();
            PokemonCard active = ps.getActivePokemon();
            if (active == null) continue;

            List<StatusEffectResult> results = statusEffectManager.processStatusEffects(active);
            for (StatusEffectResult r : results) {
                eventStore.appendEvent(state.getGameId(), EventTypeEnum.STATUS_APPLIED,
                        new StatusPayload(ownerId, active.getName(),
                                r.getEffect().name(), r.getDamageCountersAdded()));
                log.info("Status {} en {} — contadores añadidos: {}",
                        r.getEffect(), active.getName(), r.getDamageCountersAdded());
            }

            // Check for KO caused by status damage
            if (knockoutProcessor.isKnockedOut(active)) {
                UUID opponentId = state.getOpponentPlayerId(ownerId);
                KnockoutResult ko = knockoutProcessor.process(
                        state, active, ownerId, opponentId, state.getGameId());
                log.info("KO por efecto de estado: {} — premios otorgados: {}",
                        active.getName(), ko.getPrizeCardsGranted());
                anyKo = true;
            }
        }
        return anyKo;
    }

    private Optional<VictoryResult> checkVictory(ActiveState state,
                                                  UUID currentPlayerId,
                                                  UUID opponentId,
                                                  boolean opponentDeckEmpty) {
        PlayerGameState current = state.getPlayerState(currentPlayerId);
        PlayerGameState opponent = state.getPlayerState(opponentId);
        if (current == null || opponent == null) return Optional.empty();

        return victoryConditionChecker.check(
                current.getPoints(), opponent.getPoints(),
                !current.hasPokemonInPlay(), !opponent.hasPokemonInPlay(),
                opponentDeckEmpty,
                current.getPrizeCards(), opponent.getPrizeCards(),
                state.getGameId(), currentPlayerId, opponentId);
    }

    private ActiveState requireActiveState(GameState state) {
        if (!(state instanceof ActiveState)) {
            throw new IllegalStateException(
                    "BetweenTurnsPhase requiere ActiveState, recibió: "
                    + state.getClass().getSimpleName());
        }
        return (ActiveState) state;
    }

    private record StatusPayload(UUID ownerId, String pokemonName, String effect, int counters) {}
}
