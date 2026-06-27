package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.GameStatusResponseDto;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;

/**
 * Drives the AI opponent's turn in a solo game.
 *
 * <p>The engine turn flow is phase-based: DRAW → MAIN → ATTACK → (BETWEEN_TURNS = pass).
 * This service advances a player through those phases automatically: draw, end main, then
 * attack if the active Pokémon can (enough energy), otherwise skip. When the AI's turn ends
 * control returns to the human.</p>
 *
 * <p>Note: while energy attachment is stubbed in the engine, attacks fail validation, so the
 * AI (and the human) simply pass. The attack attempt is already wired and will start landing
 * damage automatically once the engine resolves energy attachment.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AiPlayerService {

    /** Safety bound so a misbehaving phase machine can never loop forever. */
    private static final int MAX_STEPS = 16;

    private final GameEngineService gameEngineService;

    /** If it is currently the AI opponent's turn, play it through to completion. */
    public void playAiTurnIfNeeded(UUID gameId) {
        // The AI cannot choose interactively: if its Active was knocked out, promote the first
        // Bench Pokémon before playing.
        autoPromoteAi(gameId);
        advanceTurn(gameId, GameBootstrapService.AI_OPPONENT_ID, true, null);
    }

    /** Promotes the AI's first Bench Pokémon when its Active slot is empty (no-op otherwise). */
    private void autoPromoteAi(UUID gameId) {
        try {
            gameEngineService.promoteActive(gameId, GameBootstrapService.AI_OPPONENT_ID, null);
        } catch (RuntimeException ex) {
            log.debug("AI auto-promote skipped: {}", ex.getMessage());
        }
    }

    /**
     * Ends the given human player's turn (advancing it to a pass) and then lets the AI play
     * its turn. Used when the human presses "end turn".
     */
    public void endHumanTurn(UUID gameId, UUID humanPlayerId) {
        advanceTurn(gameId, humanPlayerId, false, null);
        playAiTurnIfNeeded(gameId);
    }

    /**
     * Resolves the human's turn by attacking with the named attack (drawing and ending main first),
     * then lets the AI play its turn. The attack ends the turn.
     */
    public void humanAttack(UUID gameId, UUID humanPlayerId, String attackName) {
        advanceTurn(gameId, humanPlayerId, true, attackName);
        playAiTurnIfNeeded(gameId);
    }

    /**
     * Advances {@code playerId}'s turn until control leaves them (turn passes or the game ends).
     *
     * @param tryAttack  whether to attempt USE_ATTACK before skipping
     * @param attackName specific attack to use, or {@code null} to use the first available
     */
    private void advanceTurn(UUID gameId, UUID playerId, boolean tryAttack, String attackName) {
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
            log.warn("AI driver failed on {} for game {}: {}", action, gameId, ex.getMessage());
        }
    }
}
