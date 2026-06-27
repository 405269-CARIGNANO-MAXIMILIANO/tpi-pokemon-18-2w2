package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.request.GameActionRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.GameActionResponseDto;

import java.util.UUID;

public interface GameActionService {
    GameActionResponseDto processAction(UUID gameId, String username, GameActionRequestDto request);
}
