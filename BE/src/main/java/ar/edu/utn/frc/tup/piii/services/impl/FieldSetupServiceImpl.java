package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.services.FieldSetupService;
import org.springframework.stereotype.Service;

/**
 * Manages the physical board configuration at the start of a game:
 * prize cards placement and initial field verification for both players.
 */
@Service
public class FieldSetupServiceImpl implements FieldSetupService {

    /**
     * Places prize cards and configures the initial board state for both players.
     * Called from SetupPhase.onExit() once both players have confirmed their Pokemon selections.
     */
    @Override
    public void configureInitialField(GameState state) {
        // TODO: place 6 prize cards per player from their deck once GameState
        // exposes getPlayerDeck(UUID) and addPrizeCard(UUID, Card)
    }

    /**
     * Returns true when both players have placed their Active Pokemon and the setup
     * can transition to DrawPhase. Bench placement is optional (0–5 Pokemon).
     */
    @Override
    public boolean isSetupComplete(GameState state) {
        // TODO: verify both players have an Active Pokemon set once GameState
        // exposes getActivePokemon(UUID playerId)
        return false;
    }
}
