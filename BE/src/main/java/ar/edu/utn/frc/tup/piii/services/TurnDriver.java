package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.GameStatusResponseDto;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;

/**
 * Advances a single player's turn through the phase machine (DRAW → MAIN → ATTACK → pass).
 *
 * <p>Shared by the AI opponent driver ({@link AiPlayerService}) and the PvP human-vs-human flow.
 * It only ever advances the player it is given — it never triggers the opponent — so the caller
 * decides what happens next: in solo the AI plays right after the human; in PvP control simply
 * passes to the other human, who acts on their own turn.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TurnDriver {

    /** Safety bound so a misbehaving phase machine can never loop forever. */
    private static final int MAX_STEPS = 16;

    private final GameEngineService gameEngineService;

    /**
     * Advances {@code playerId}'s turn until control leaves them (turn passes or the game ends).
     *
     * @param tryAttack  whether to attempt USE_ATTACK before skipping
     * @param attackName specific attack to use, or {@code null} to use the first available
     */
    public void advanceTurn(UUID gameId, UUID playerId, boolean tryAttack, String attackName) {
        advanceTurn(gameId, playerId, tryAttack, attackName, false);
    }

    public void advanceTurn(UUID gameId, UUID playerId, boolean tryAttack, String attackName,
                            boolean autoAttachEnergy) {
        for (int step = 0; step < MAX_STEPS; step++) {
            GameStatusResponseDto status;
            try {
                status = gameEngineService.getGameStatus(gameId);
            } catch (RuntimeException ex) {
                return; // game no longer active (e.g. removed after GAME_OVER)
            }

            if (!"ACTIVE".equals(status.gameState())
                    || !playerId.equals(status.currentTurnPlayerId())) {
                return; // not this player's turn anymore
            }

            Set<String> actions = status.validActions();

            if (actions.contains(ActionTypeEnum.DRAW_CARD.name())) {
                run(gameId, playerId, ActionTypeEnum.DRAW_CARD);
            } else if (actions.contains(ActionTypeEnum.END_TURN.name())) {
                if (autoAttachEnergy) tryAttachEnergy(gameId, playerId);
                run(gameId, playerId, ActionTypeEnum.END_TURN);
            } else if (actions.contains(ActionTypeEnum.USE_ATTACK.name())) {
                boolean attacked = tryAttack && attack(gameId, playerId, attackName);
                if (!attacked) {
                    run(gameId, playerId, ActionTypeEnum.SKIP_ATTACK);
                }
            } else if (actions.contains(ActionTypeEnum.SKIP_ATTACK.name())) {
                run(gameId, playerId, ActionTypeEnum.SKIP_ATTACK);
            } else {
                return; // nothing this driver knows how to do
            }
        }
        log.warn("advanceTurn for player {} in game {} hit the step limit", playerId, gameId);
    }

    private void tryAttachEnergy(UUID gameId, UUID playerId) {
        try {
            gameEngineService.findFirstEnergyInHand(gameId, playerId).ifPresent(energyId ->
                    gameEngineService.executeAction(gameId, playerId,
                            ActionTypeEnum.ATTACH_ENERGY, null, energyId, null));
        } catch (RuntimeException ex) {
            log.debug("Auto-attach energy skipped for {}: {}", playerId, ex.getMessage());
        }
    }

    private boolean attack(UUID gameId, UUID playerId, String attackName) {
        try {
            return gameEngineService
                    .executeAction(gameId, playerId, ActionTypeEnum.USE_ATTACK, attackName)
                    .isSuccess();
        } catch (RuntimeException ex) {
            log.debug("Attack not applicable: {}", ex.getMessage());
            return false;
        }
    }

    private void run(UUID gameId, UUID playerId, ActionTypeEnum action) {
        try {
            gameEngineService.executeAction(gameId, playerId, action);
        } catch (RuntimeException ex) {
            log.warn("Turn driver failed on {} for game {}: {}", action, gameId, ex.getMessage());
        }
    }
}
