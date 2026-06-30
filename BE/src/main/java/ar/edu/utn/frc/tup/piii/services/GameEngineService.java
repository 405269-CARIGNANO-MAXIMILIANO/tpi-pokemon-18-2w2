package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.GameStatusResponseDto;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface GameEngineService {

    UUID createNewGame(UUID player1Id, UUID player2Id);

    void startSetup(UUID gameId, PlayerGameState player1State, PlayerGameState player2State);

    void activateGame(UUID gameId, UUID firstPlayerId);

    ActionResult executeAction(UUID gameId, UUID playerId, ActionTypeEnum actionType);

    ActionResult executeAction(UUID gameId, UUID playerId, ActionTypeEnum actionType, String attackName);

    ActionResult executeAction(UUID gameId, UUID playerId, ActionTypeEnum actionType,
                               String attackName, String cardId, String targetId);

    Optional<String> findFirstEnergyInHand(UUID gameId, UUID playerId);

    List<String> findBasicPokemonsInHand(UUID gameId, UUID playerId);

    String findBestAttackName(UUID gameId, UUID playerId);

    int getBenchSize(UUID gameId, UUID playerId);

    List<String[]> findEvolutionPairs(UUID gameId, UUID playerId);

    ActionResult playCardFromHand(UUID gameId, UUID playerId, String cardId, String targetId, String zone);

    ActionResult retreat(UUID gameId, UUID playerId, String benchPokemonId);

    ActionResult validateAttack(UUID gameId, UUID playerId, String attackName);

    ActionResult promoteActive(UUID gameId, UUID playerId, String benchPokemonId);

    ActionResult chooseActiveAndStart(UUID gameId, UUID playerId, String cardId);

    void abandonGame(UUID gameId, UUID playerId);

    GameState getGameState(UUID gameId);

    boolean isSoloGame(UUID gameId);

    Set<ActionTypeEnum> getValidActions(UUID gameId);

    GameStatusResponseDto getGameStatus(UUID gameId);

    Optional<VictoryResult> checkVictory(UUID gameId, UUID player1Id, UUID player2Id);

    Optional<UUID> findLiveActiveGameId(UUID playerId);
}
