package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProgressResponseDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerProgressRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlayerServiceImpl implements PlayerService {

    private final PlayerRepository playerRepository;
    private final PlayerProgressRepository playerProgressRepository;

    @Override
    public PlayerProfileResponseDto getPlayerProfile(String username) {
        PlayerEntity player = playerRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Player not found: " + username));

        return new PlayerProfileResponseDto(
                player.getId(),
                player.getUsername(),
                player.getEmail(),
                player.getAvatarUrl(),
                player.getCreatedAt(),
                player.getElo(),
                toRankName(player.getElo()),
                player.getCredits()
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

    private String toRankName(int elo) {
        if (elo >= 2000) return "Diamond";
        if (elo >= 1500) return "Platinum";
        if (elo >= 1000) return "Gold";
        if (elo >= 500)  return "Silver";
        return "Bronze";
    }
}
