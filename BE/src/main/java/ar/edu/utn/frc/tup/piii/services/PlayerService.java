package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdatePlayerRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProgressResponseDto;

import java.util.UUID;

public interface PlayerService {
    PlayerProfileResponseDto getPlayerProfile(String username);
    PlayerProgressResponseDto getPlayerProgress(UUID playerId);
    AuthResponseDto updateProfile(String username, UpdatePlayerRequestDto dto);
    void deleteAccount(String username);
    void deductCredits(UUID playerId, int amount);
}
