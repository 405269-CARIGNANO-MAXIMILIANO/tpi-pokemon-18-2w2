package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.entities.PlayerProgressEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerProgressRepository;
import ar.edu.utn.frc.tup.piii.services.LevelService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LevelServiceImpl implements LevelService {
    private final PlayerProgressRepository playerProgressRepository;

    private static final int[] XP_PER_LEVEL = {
            100,  // level 1 → 2
            200,  // level 2 → 3
            350,  // level 3 → 4
            500,  // level 4 → 5
            900,  // level 6 → 7
            700,  // level 5 → 6
            1100, // level 7 → 8
            1400, // level 8 → 9
            1700, // level 9 → 10
            2000  // level 10+
    };

    @Override
    @Transactional
    public boolean addExperience(UUID playerId, int xpToAdd) {

        PlayerProgressEntity progress = playerProgressRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new IllegalStateException(
                        "Progress not found for player with id=" + playerId
                ));

        progress.setExperience(progress.getExperience() + xpToAdd);

        boolean leveledUp = false;

        // Verifica si sube uno o más niveles
        while (progress.getExperience() >= progress.getExperienceToNext()) {
            progress.setExperience(progress.getExperience() - progress.getExperienceToNext());
            progress.setLevel(progress.getLevel() + 1);
            progress.setExperienceToNext(calculateXpForNextLevel(progress.getLevel()));
            leveledUp = true;

            // Desbloquea modos según nivel alcanzado
            unlockFeatures(progress);
        }

        playerProgressRepository.save(progress);

        return leveledUp;
    }

    @Override
    public int calculateXpForNextLevel(int level) {
        if (level - 1 < XP_PER_LEVEL.length) {
            return XP_PER_LEVEL[level - 1];
        }
        // Para niveles muy altos crece linealmente
        return 2000 + (level - XP_PER_LEVEL.length) * 300;
    }

    private void unlockFeatures(PlayerProgressEntity progress) {
        if (progress.getLevel() >= 3) {
            progress.setSoloModeUnlocked(true);
        }
        if (progress.getLevel() >= 10) {
            progress.setVersusModeUnlocked(true);
        }
        if (progress.getLevel() >= 15) {
            progress.setTradeUnlocked(true);
        }
    }
}
