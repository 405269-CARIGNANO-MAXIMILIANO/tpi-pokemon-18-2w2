package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdatePlayerRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerCollectionCardDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProgressResponseDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;

import ar.edu.utn.frc.tup.piii.repositories.PlayerCollectionRepository;

import ar.edu.utn.frc.tup.piii.exception.InsufficientCreditsException;

import ar.edu.utn.frc.tup.piii.repositories.PlayerProgressRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheChainService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import ar.edu.utn.frc.tup.piii.utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlayerServiceImpl implements PlayerService {

    private final PlayerRepository playerRepository;
    private final PlayerProgressRepository playerProgressRepository;
    private final PlayerCollectionRepository playerCollectionRepository;
    private final CardCacheChainService cardCacheChainService;
    private final JwtUtil jwtUtil;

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

    @Override
    public List<PlayerCollectionCardDto> getPlayerCards(UUID playerId) {
        List<PlayerCollectionEntity> entries = playerCollectionRepository.findByPlayerId(playerId);
        if (entries.isEmpty()) {
            return List.of();
        }

        List<String> cardIds = entries.stream()
                .map(PlayerCollectionEntity::getCardId)
                .collect(Collectors.toList());

        Map<String, PokemonTcgCardDto> cardMap = cardCacheChainService.bulkFetchAPI(cardIds);

        return entries.stream()
                .map(entry -> {
                    PokemonTcgCardDto dto = cardMap.get(entry.getCardId());
                    CardResponseDto cardDto = dto != null ? toCardResponseDto(dto) : null;
                    return new PlayerCollectionCardDto(entry.getCardId(), entry.getQuantity(), entry.getObtainedAt(), cardDto);
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AuthResponseDto updateProfile(String username, UpdatePlayerRequestDto dto) {
        PlayerEntity player = playerRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Player not found: " + username));

        if (!player.getUsername().equals(dto.username()) &&
                playerRepository.existsByUsername(dto.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }
        if (!player.getEmail().equals(dto.email()) &&
                playerRepository.existsByEmail(dto.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
        }

        player.setUsername(dto.username());
        player.setEmail(dto.email());
        player.setAvatarUrl(dto.avatarUrl());
        playerRepository.save(player);

        return AuthResponseDto.builder()
                .id(player.getId())
                .token(jwtUtil.generateToken(player.getUsername()))
                .username(player.getUsername())
                .email(player.getEmail())
                .avatarUrl(player.getAvatarUrl())
                .elo(player.getElo())
                .rankName(toRankName(player.getElo()))
                .credits(player.getCredits())
                .build();
    }

    @Override
    @Transactional
    public void deductCredits(UUID playerId, int amount) {
        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new UsernameNotFoundException("Player not found with id=" + playerId));
        if (player.getCredits() < amount) {
            throw new InsufficientCreditsException(amount, player.getCredits());
        }
        player.setCredits(player.getCredits() - amount);
        playerRepository.save(player);
    }

    @Override
    @Transactional
    public void deleteAccount(String username) {
        PlayerEntity player = playerRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Player not found: " + username));
        playerRepository.delete(player);
    }

    private CardResponseDto toCardResponseDto(PokemonTcgCardDto dto) {
        return new CardResponseDto(
                dto.id(), dto.name(), dto.supertype(), dto.subtypes(), dto.hp(),
                dto.types(), dto.evolvesFrom(), dto.attacks(), dto.abilities(),
                dto.weaknesses(), dto.resistances(), dto.retreatCost(), dto.rarity(), dto.images()
        );
    }

    private String toRankName(int elo) {
        if (elo >= 2000) return "Diamond";
        if (elo >= 1500) return "Platinum";
        if (elo >= 1000) return "Gold";
        if (elo >= 500)  return "Silver";
        return "Bronze";
    }
}
