package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.services.AiPlayerService;
import ar.edu.utn.frc.tup.piii.services.GameBootstrapService;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.TurnDriver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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
public class AiPlayerServiceImpl implements AiPlayerService {

    private final GameEngineService gameEngineService;
    private final TurnDriver turnDriver;

    /** If it is currently the AI opponent's turn, play it through to completion. */
    @Override
    public void playAiTurnIfNeeded(UUID gameId) {
        autoPromoteAi(gameId);
        UUID aiId = GameBootstrapService.AI_OPPONENT_ID;
        // Pick the highest-damage usable attack so the AI never wastes its turn on a 0-damage move
        // when a damaging attack is available.
        String bestAttack = null;
        try {
            bestAttack = gameEngineService.findBestAttackName(gameId, aiId);
        } catch (RuntimeException ex) {
            log.debug("Could not determine best attack for AI: {}", ex.getMessage());
        }
        turnDriver.advanceTurn(gameId, aiId, true, bestAttack, true);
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
    @Override
    public void endHumanTurn(UUID gameId, UUID humanPlayerId) {
        turnDriver.advanceTurn(gameId, humanPlayerId, false, null);
        playAiTurnIfNeeded(gameId);
    }

    /**
     * Resolves the human's turn by attacking with the named attack (drawing and ending main first),
     * then lets the AI play its turn. The attack ends the turn.
     */
    @Override
    public void humanAttack(UUID gameId, UUID humanPlayerId, String attackName) {
        turnDriver.advanceTurn(gameId, humanPlayerId, true, attackName);
        playAiTurnIfNeeded(gameId);
    }
}
