package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;

/**
 * Contract for managing the physical board configuration at the start of a game.
 */
public interface FieldSetupService {

    void configureInitialField(GameState state);

    boolean isSetupComplete(GameState state);
}
