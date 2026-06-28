package ar.edu.utn.frc.tup.piii.engine.strategy.trainer;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.turn.PlayerAction;

public record TrainerEffectContext(
        ActiveState state,
        PlayerGameState actingPlayer,
        PlayerGameState opponentPlayer,
        PlayerAction action
) {}
