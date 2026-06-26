package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.pack.FreePackStatusResponseDto;
import ar.edu.utn.frc.tup.piii.entities.FreePackCooldownEntity;
import ar.edu.utn.frc.tup.piii.repositories.FreePackCooldownRepository;
import ar.edu.utn.frc.tup.piii.services.FreePackCooldownService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FreePackCooldownServiceImpl implements FreePackCooldownService {

    // package-private so tests can reference it without hardcoding the value
    static final long COOLDOWN_HOURS = 12;

    private final FreePackCooldownRepository freePackCooldownRepository;

    @Override
    @Transactional(readOnly = true)
    public boolean canClaimFreePack(UUID playerId) {
        Optional<FreePackCooldownEntity> cooldown = freePackCooldownRepository.findByPlayerId(playerId);
        return cooldown.isEmpty() || LocalDateTime.now().isAfter(cooldown.get().getNextFreePackAt());
    }

    @Override
    @Transactional
    public void registerClaim(UUID playerId) {
        LocalDateTime now = LocalDateTime.now();

        FreePackCooldownEntity cooldown = freePackCooldownRepository
                .findByPlayerId(playerId)
                .orElse(FreePackCooldownEntity.builder().playerId(playerId).build());

        cooldown.setLastFreePackAt(now);
        cooldown.setNextFreePackAt(now.plusHours(COOLDOWN_HOURS));

        freePackCooldownRepository.save(cooldown);
    }

    @Override
    @Transactional(readOnly = true)
    public FreePackStatusResponseDto getStatus(UUID playerId) {
        Optional<FreePackCooldownEntity> cooldown = freePackCooldownRepository.findByPlayerId(playerId);

        if (cooldown.isEmpty() || LocalDateTime.now().isAfter(cooldown.get().getNextFreePackAt())) {
            return new FreePackStatusResponseDto(true, 0, null);
        }

        LocalDateTime nextAvailableAt = cooldown.get().getNextFreePackAt();
        // +1 to avoid showing 0 minutes when seconds remain
        long minutesRemaining = ChronoUnit.MINUTES.between(LocalDateTime.now(), nextAvailableAt) + 1;

        return new FreePackStatusResponseDto(false, minutesRemaining, nextAvailableAt);
    }
}
