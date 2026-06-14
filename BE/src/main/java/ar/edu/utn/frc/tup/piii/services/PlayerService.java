package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProgressResponseDto;

import java.util.UUID;

/**
 * Contract for player profile and progress queries.
 */
public interface PlayerService {

    PlayerProfileResponseDto getPlayerProfile(UUID playerId);

    PlayerProgressResponseDto getPlayerProgress(UUID playerId);
}
