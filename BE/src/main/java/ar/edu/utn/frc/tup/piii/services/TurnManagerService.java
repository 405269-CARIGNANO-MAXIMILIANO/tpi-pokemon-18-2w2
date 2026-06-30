package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface TurnManagerService {

    void startGame(UUID gameId, GameState gameState);

    ActionResult handleAction(UUID gameId, UUID playerId, ActionTypeEnum actionType);

    boolean forceTransition(UUID gameId, TurnPhaseTypeEnum targetPhase);

    Set<ActionTypeEnum> getValidActions(UUID gameId);

    TurnPhaseTypeEnum getCurrentPhase(UUID gameId);

    List<TurnPhaseTypeEnum> getPhaseHistory(UUID gameId);

    GameState getGameState(UUID gameId);

    void endSession(UUID gameId);
}
