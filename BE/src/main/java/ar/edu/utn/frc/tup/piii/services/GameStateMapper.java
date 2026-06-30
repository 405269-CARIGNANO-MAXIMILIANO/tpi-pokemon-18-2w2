package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.GameEventDto;
import ar.edu.utn.frc.tup.piii.dtos.response.GameStateResponseDto;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;

import java.util.UUID;

public interface GameStateMapper {

    GameStateResponseDto toView(GameEntity entity, GameState state, UUID viewerId, GameEventDto lastEvent);
}
