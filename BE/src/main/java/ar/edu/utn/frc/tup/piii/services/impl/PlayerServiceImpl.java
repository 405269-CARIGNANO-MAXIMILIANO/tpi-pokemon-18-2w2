package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProgressResponseDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerProgressRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.IPlayerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlayerServiceImpl implements IPlayerService {

    private final PlayerRepository playerRepository;
    private final PlayerProgressRepository playerProgressRepository;

    @Override
    public PlayerProfileResponseDto getPlayerProfile(UUID playerId) {
        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Player not found with id=" + playerId
                ));

        return new PlayerProfileResponseDto(
                player.getId(),
                player.getUsername(),
                player.getCreatedAt(),
                player.getProgress().getLevel(),
                player.getProgress().getExperience()
        );
    }

    @Override
    public PlayerProgressResponseDto getPlayerProgress(UUID playerId) {
        return playerProgressRepository.findByPlayerId(playerId)
                .map(progress -> new PlayerProgressResponseDto(
                        progress.getLevel(),
                        progress.getExperience(),
                        progress.getExperienceToNext(),
                        progress.isSoloModeUnlocked(),
                        progress.isVersusModeUnlocked(),
                        progress.isTradeUnlocked()
                ))
                .orElseThrow(() -> new IllegalStateException(
                        "Progress not found for player with id=" + playerId
                ));
    }
}
