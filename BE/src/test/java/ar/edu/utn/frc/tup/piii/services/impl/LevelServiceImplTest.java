package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.entities.PlayerProgressEntity;
import ar.edu.utn.frc.tup.piii.enums.PackType;
import ar.edu.utn.frc.tup.piii.repositories.PlayerProgressRepository;
import ar.edu.utn.frc.tup.piii.services.PackService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LevelServiceImplTest {

    @Mock
    private PlayerProgressRepository playerProgressRepository;

    @Mock
    private PackService packService;

    @InjectMocks
    private LevelServiceImpl service;

    private UUID playerId;
    private PlayerProgressEntity progress;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();

        progress = PlayerProgressEntity.builder()
                .playerId(playerId)
                .level(1)
                .experience(0)
                .experienceToNext(100)
                .soloModeUnlocked(false)
                .versusModeUnlocked(false)
                .tradeUnlocked(false)
                .build();
    }

    // ---------------------------------------------------------
    // calculateXpForNextLevel
    // ---------------------------------------------------------

    @Test
    void calculateXpForNextLevelShouldReturnConfiguredValues() {

        assertEquals(100, service.calculateXpForNextLevel(1));
        assertEquals(200, service.calculateXpForNextLevel(2));
        assertEquals(350, service.calculateXpForNextLevel(3));
        assertEquals(500, service.calculateXpForNextLevel(4));
        assertEquals(700, service.calculateXpForNextLevel(5));
        assertEquals(900, service.calculateXpForNextLevel(6));
        assertEquals(1100, service.calculateXpForNextLevel(7));
        assertEquals(1400, service.calculateXpForNextLevel(8));
        assertEquals(1700, service.calculateXpForNextLevel(9));
        assertEquals(2000, service.calculateXpForNextLevel(10));
    }

    @Test
    void calculateXpForNextLevelShouldCalculateLevelsAboveTen() {

        assertEquals(2300, service.calculateXpForNextLevel(11));
        assertEquals(2600, service.calculateXpForNextLevel(12));
        assertEquals(3500, service.calculateXpForNextLevel(15));
    }

    // ---------------------------------------------------------
    // addExperience
    // ---------------------------------------------------------

    @Test
    void addExperienceShouldThrowExceptionWhenProgressDoesNotExist() {

        when(playerProgressRepository.findByPlayerId(playerId))
                .thenReturn(Optional.empty());

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> service.addExperience(playerId, 50)
        );

        assertTrue(ex.getMessage().contains(playerId.toString()));

        verify(playerProgressRepository, never()).save(any());
        verifyNoInteractions(packService);
    }

    @Test
    void addExperienceShouldAddXpWithoutLevelingUp() {

        when(playerProgressRepository.findByPlayerId(playerId))
                .thenReturn(Optional.of(progress));

        boolean result = service.addExperience(playerId, 50);

        assertFalse(result);

        assertEquals(50, progress.getExperience());
        assertEquals(1, progress.getLevel());
        assertEquals(100, progress.getExperienceToNext());

        verify(playerProgressRepository).save(progress);
        verify(packService, never())
                .createPendingPack(any(), any());
    }

    @Test
    void addExperienceShouldLevelUpOnce() {

        progress.setExperience(90);

        when(playerProgressRepository.findByPlayerId(playerId))
                .thenReturn(Optional.of(progress));

        boolean result = service.addExperience(playerId, 20);

        assertTrue(result);

        assertEquals(2, progress.getLevel());
        assertEquals(10, progress.getExperience());
        assertEquals(200, progress.getExperienceToNext());

        verify(packService)
                .createPendingPack(playerId, PackType.LEVEL_UP);

        verify(playerProgressRepository)
                .save(progress);
    }

    @Test
    void addExperienceShouldUnlockSoloModeAtLevelThree() {

        progress.setLevel(2);
        progress.setExperience(180);
        progress.setExperienceToNext(200);

        when(playerProgressRepository.findByPlayerId(playerId))
                .thenReturn(Optional.of(progress));

        boolean result = service.addExperience(playerId, 30);

        assertTrue(result);

        assertEquals(3, progress.getLevel());
        assertEquals(10, progress.getExperience());
        assertTrue(progress.isSoloModeUnlocked());

        verify(packService)
                .createPendingPack(playerId, PackType.LEVEL_UP);

        verify(playerProgressRepository)
                .save(progress);
    }

    @Test
    void addExperienceShouldLevelUpMultipleTimes() {

        progress.setLevel(1);
        progress.setExperience(0);
        progress.setExperienceToNext(100);

        when(playerProgressRepository.findByPlayerId(playerId))
                .thenReturn(Optional.of(progress));

        boolean result = service.addExperience(playerId, 350);

        assertTrue(result);

        // Nivel 1 -> 2 (100 XP)
        // Nivel 2 -> 3 (200 XP)
        // Restan 50 XP
        assertEquals(3, progress.getLevel());
        assertEquals(50, progress.getExperience());
        assertEquals(350, progress.getExperienceToNext());

        assertTrue(progress.isSoloModeUnlocked());
        assertFalse(progress.isVersusModeUnlocked());
        assertFalse(progress.isTradeUnlocked());

        verify(packService, times(2))
                .createPendingPack(playerId, PackType.LEVEL_UP);

        verify(playerProgressRepository).save(progress);
    }

    @Test
    void addExperienceShouldUnlockVersusMode() {

        progress.setLevel(9);
        progress.setExperience(1600);
        progress.setExperienceToNext(1700);

        when(playerProgressRepository.findByPlayerId(playerId))
                .thenReturn(Optional.of(progress));

        boolean result = service.addExperience(playerId, 200);

        assertTrue(result);

        assertEquals(10, progress.getLevel());
        assertEquals(100, progress.getExperience());
        assertEquals(2000, progress.getExperienceToNext());

        assertTrue(progress.isSoloModeUnlocked());
        assertTrue(progress.isVersusModeUnlocked());
        assertFalse(progress.isTradeUnlocked());

        verify(packService)
                .createPendingPack(playerId, PackType.LEVEL_UP);

        verify(playerProgressRepository).save(progress);
    }

    @Test
    void addExperienceShouldUnlockTradeMode() {

        progress.setLevel(14);
        progress.setExperience(1900);
        progress.setExperienceToNext(2000);

        when(playerProgressRepository.findByPlayerId(playerId))
                .thenReturn(Optional.of(progress));

        boolean result = service.addExperience(playerId, 200);

        assertTrue(result);

        assertEquals(15, progress.getLevel());
        assertEquals(100, progress.getExperience());

        // Fórmula del else para niveles > 10
        assertEquals(3500, progress.getExperienceToNext());

        assertTrue(progress.isSoloModeUnlocked());
        assertTrue(progress.isVersusModeUnlocked());
        assertTrue(progress.isTradeUnlocked());

        verify(packService)
                .createPendingPack(playerId, PackType.LEVEL_UP);

        verify(playerProgressRepository).save(progress);
    }

    @Test
    void addExperienceShouldSaveModifiedEntity() {

        when(playerProgressRepository.findByPlayerId(playerId))
                .thenReturn(Optional.of(progress));

        service.addExperience(playerId, 10);

        ArgumentCaptor<PlayerProgressEntity> captor =
                ArgumentCaptor.forClass(PlayerProgressEntity.class);

        verify(playerProgressRepository).save(captor.capture());

        PlayerProgressEntity saved = captor.getValue();

        assertEquals(playerId, saved.getPlayerId());
        assertEquals(10, saved.getExperience());
        assertEquals(1, saved.getLevel());
    }

    @Test
    void addExperienceShouldCallRepositoryOnlyOnce() {

        when(playerProgressRepository.findByPlayerId(playerId))
                .thenReturn(Optional.of(progress));

        service.addExperience(playerId, 25);

        verify(playerProgressRepository, times(1))
                .findByPlayerId(playerId);

        verify(playerProgressRepository, times(1))
                .save(progress);
    }

    @Test
    void addExperienceShouldCreateOnePackPerLevelUp() {

        progress.setLevel(1);
        progress.setExperience(0);
        progress.setExperienceToNext(100);

        when(playerProgressRepository.findByPlayerId(playerId))
                .thenReturn(Optional.of(progress));

        service.addExperience(playerId, 700);

        verify(packService, times(3))
                .createPendingPack(playerId, PackType.LEVEL_UP);

        assertEquals(4, progress.getLevel());
        assertEquals(50, progress.getExperience());
        assertEquals(500, progress.getExperienceToNext());
    }
}
