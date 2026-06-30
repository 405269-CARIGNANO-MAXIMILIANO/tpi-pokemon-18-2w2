package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.turn.PlayerAction;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import ar.edu.utn.frc.tup.piii.services.TurnManagerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TurnManagerServiceImpl implements TurnManagerService {

    private final TurnManager turnManager;
    private final EventStoreService eventStore;

    @Override
    public void startGame(UUID gameId, GameState gameState) {
        turnManager.initGame(gameId, gameState, TurnPhaseTypeEnum.SETUP);
        eventStore.appendEvent(gameId, EventTypeEnum.PHASE_CHANGED,
                new PhaseChangePayload(null, TurnPhaseTypeEnum.SETUP));
        log.info("Game {} — turn session started in SETUP phase", gameId);
    }

    @Override
    public ActionResult handleAction(UUID gameId, UUID playerId, ActionTypeEnum actionType) {
        log.info("Game {} — player {} executing action {}", gameId, playerId, actionType);
        PlayerAction action = new PlayerAction(actionType);

        TurnPhaseTypeEnum phaseBefore = turnManager.getCurrentPhaseType(gameId);
        ActionResult result = turnManager.handleAction(gameId, action);

        if (result.isSuccess()) {
            eventStore.appendEvent(gameId, EventTypeEnum.TURN_ENDED,
                    new ActionPayload(playerId, actionType));
            if (result.hasTransition()) {
                eventStore.appendEvent(gameId, EventTypeEnum.PHASE_CHANGED,
                        new PhaseChangePayload(phaseBefore, result.getNextPhase()));
                log.info("Game {} — phase transition {} → {}", gameId, phaseBefore, result.getNextPhase());
            }
        } else {
            log.warn("Game {} — action {} rejected: {}", gameId, actionType, result.getMessage());
        }

        return result;
    }

    @Override
    public boolean forceTransition(UUID gameId, TurnPhaseTypeEnum targetPhase) {
        TurnPhaseTypeEnum current = turnManager.getCurrentPhaseType(gameId);
        boolean success = turnManager.transitionTo(gameId, targetPhase);
        if (success) {
            eventStore.appendEvent(gameId, EventTypeEnum.PHASE_CHANGED,
                    new PhaseChangePayload(current, targetPhase));
        }
        return success;
    }

    @Override
    public Set<ActionTypeEnum> getValidActions(UUID gameId) {
        return turnManager.getCurrentValidActions(gameId);
    }

    @Override
    public TurnPhaseTypeEnum getCurrentPhase(UUID gameId) {
        return turnManager.getCurrentPhaseType(gameId);
    }

    @Override
    public List<TurnPhaseTypeEnum> getPhaseHistory(UUID gameId) {
        return turnManager.getPhaseHistory(gameId);
    }

    @Override
    public GameState getGameState(UUID gameId) {
        return turnManager.getGameState(gameId);
    }

    @Override
    public void endSession(UUID gameId) {
        turnManager.removeSession(gameId);
    }

    private record PhaseChangePayload(TurnPhaseTypeEnum from, TurnPhaseTypeEnum to) {}
    private record ActionPayload(UUID playerId, ActionTypeEnum actionType) {}
}
