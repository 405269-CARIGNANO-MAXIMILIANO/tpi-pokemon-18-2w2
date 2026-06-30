package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.GameEventDto;
import ar.edu.utn.frc.tup.piii.dtos.response.GameStatusResponseDto;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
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
    private final GameStateBroadcaster broadcaster;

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
                run(gameId, playerId, ActionTypeEnum.DRAW_CARD, autoAttachEnergy ? "Bot drew a card." : null);
            } else if (actions.contains(ActionTypeEnum.END_TURN.name())) {
                if (autoAttachEnergy) {
                    tryEvolvePokemons(gameId, playerId);
                    tryPlayBasicsToBench(gameId, playerId);
                    tryAttachEnergy(gameId, playerId);
                    sleep(400);
                }
                run(gameId, playerId, ActionTypeEnum.END_TURN, null);
            } else if (actions.contains(ActionTypeEnum.USE_ATTACK.name())) {
                boolean attacked = tryAttack && attackAndBroadcast(gameId, playerId, attackName);
                if (!attacked) {
                    run(gameId, playerId, ActionTypeEnum.SKIP_ATTACK,
                            autoAttachEnergy ? "Bot skipped their attack." : null);
                }
                if (autoAttachEnergy) {
                    broadcaster.broadcastState(gameId,
                            GameEventDto.of("BOT_ACTION", "Bot's turn ended.", playerId));
                }
            } else if (actions.contains(ActionTypeEnum.SKIP_ATTACK.name())) {
                run(gameId, playerId, ActionTypeEnum.SKIP_ATTACK,
                        autoAttachEnergy ? "Bot skipped their attack." : null);
                if (autoAttachEnergy) {
                    broadcaster.broadcastState(gameId,
                            GameEventDto.of("BOT_ACTION", "Bot's turn ended.", playerId));
                }
            } else {
                return; // nothing this driver knows how to do
            }
        }
        log.warn("advanceTurn for player {} in game {} hit the step limit", playerId, gameId);
    }

    private void tryEvolvePokemons(UUID gameId, UUID playerId) {
        try {
            java.util.List<String[]> pairs = gameEngineService.findEvolutionPairs(gameId, playerId);
            for (String[] pair : pairs) {
                try {
                    ActionResult result = gameEngineService.executeAction(gameId, playerId,
                            ActionTypeEnum.EVOLVE_POKEMON, null, pair[0], pair[1]);
                    if (result.isSuccess()) {
                        String msg = result.getMessage() != null ? result.getMessage() : "Bot evolved a Pokémon";
                        broadcaster.broadcastState(gameId, GameEventDto.of("BOT_ACTION", msg, playerId));
                        sleep(500);
                    }
                } catch (RuntimeException ex) {
                    log.debug("Auto-evolve skipped for card {}: {}", pair[0], ex.getMessage());
                }
            }
        } catch (RuntimeException ex) {
            log.debug("Auto-evolve skipped for {}: {}", playerId, ex.getMessage());
        }
    }

    private void tryPlayBasicsToBench(UUID gameId, UUID playerId) {
        try {
            java.util.List<String> basics = gameEngineService.findBasicPokemonsInHand(gameId, playerId);
            for (String cardId : basics) {
                if (gameEngineService.getBenchSize(gameId, playerId) >= 5) break;
                try {
                    ActionResult result = gameEngineService.executeAction(gameId, playerId,
                            ActionTypeEnum.PLAY_BASIC_POKEMON, null, cardId, "BENCH");
                    if (result.isSuccess()) {
                        String msg = result.getMessage() != null ? result.getMessage() : "Bot placed a Pokémon on bench";
                        broadcaster.broadcastState(gameId, GameEventDto.of("BOT_ACTION", msg, playerId));
                        sleep(500);
                    }
                } catch (RuntimeException ex) {
                    log.debug("Auto-bench basic skipped for card {}: {}", cardId, ex.getMessage());
                }
            }
        } catch (RuntimeException ex) {
            log.debug("Auto-bench basics skipped for {}: {}", playerId, ex.getMessage());
        }
    }

    private void tryAttachEnergy(UUID gameId, UUID playerId) {
        try {
            gameEngineService.findFirstEnergyInHand(gameId, playerId).ifPresent(energyId -> {
                ActionResult result = gameEngineService.executeAction(gameId, playerId,
                        ActionTypeEnum.ATTACH_ENERGY, null, energyId, null);
                if (result.isSuccess()) {
                    String msg = result.getMessage() != null ? result.getMessage() : "Bot attached energy";
                    broadcaster.broadcastState(gameId, GameEventDto.of("BOT_ACTION", msg, playerId));
                    sleep(500);
                }
            });
        } catch (RuntimeException ex) {
            log.debug("Auto-attach energy skipped for {}: {}", playerId, ex.getMessage());
        }
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private boolean attackAndBroadcast(UUID gameId, UUID playerId, String attackName) {
        try {
            ActionResult result = gameEngineService
                    .executeAction(gameId, playerId, ActionTypeEnum.USE_ATTACK, attackName);
            if (result.isSuccess() && result.getMessage() != null) {
                broadcaster.broadcastState(gameId, GameEventDto.of("ATTACK_RESOLVED", result.getMessage(), playerId));
            }
            if (result.isSuccess()) {
                for (String log : result.getExtraLogs()) {
                    broadcaster.broadcastState(gameId, GameEventDto.of("KNOCKOUT", log, playerId));
                }
            }
            return result.isSuccess();
        } catch (RuntimeException ex) {
            log.debug("Attack not applicable: {}", ex.getMessage());
            return false;
        }
    }

    private void run(UUID gameId, UUID playerId, ActionTypeEnum action, String broadcastMsg) {
        try {
            gameEngineService.executeAction(gameId, playerId, action);
            if (broadcastMsg != null) {
                broadcaster.broadcastState(gameId, GameEventDto.of("BOT_ACTION", broadcastMsg, playerId));
            }
        } catch (RuntimeException ex) {
            log.warn("Turn driver failed on {} for game {}: {}", action, gameId, ex.getMessage());
        }
    }
}
