package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdatePlayerRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerCollectionCardDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProgressResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerSummaryDto;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlayerService {
    PlayerProfileResponseDto getPlayerProfile(String username);
    PlayerSummaryDto getPlayerById(UUID id);
    PlayerProgressResponseDto getPlayerProgress(UUID playerId);
    AuthResponseDto updateProfile(String username, UpdatePlayerRequestDto dto);
    void deleteAccount(String username);
    void deductCredits(UUID playerId, int amount);
    void addCredits(UUID playerId, int amount);
    List<PlayerCollectionCardDto> getPlayerCollection(UUID playerId);
    Optional<UUID> findActiveGameId(UUID playerId);
}
