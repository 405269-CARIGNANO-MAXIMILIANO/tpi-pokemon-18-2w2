package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.pack.FreePackStatusResponseDto;
import ar.edu.utn.frc.tup.piii.entities.FreePackCooldownEntity;
import ar.edu.utn.frc.tup.piii.repositories.FreePackCooldownRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("FreePackCooldownServiceImpl")
class FreePackCooldownServiceImplTest {

    @Mock
    private FreePackCooldownRepository freePackCooldownRepository;

    @InjectMocks
    private FreePackCooldownServiceImpl service;

    @Nested
    @DisplayName("canClaimFreePack")
    class CanClaimFreePack {

        @Test
        @DisplayName("returns true when no cooldown record exists")
        void trueWhenNoCooldownRecord() {
            UUID playerId = UUID.randomUUID();
            when(freePackCooldownRepository.findByPlayerId(playerId)).thenReturn(Optional.empty());

            assertThat(service.canClaimFreePack(playerId)).isTrue();
        }

        @Test
        @DisplayName("returns true when cooldown has expired")
        void trueWhenCooldownExpired() {
            UUID playerId = UUID.randomUUID();
            FreePackCooldownEntity entity = FreePackCooldownEntity.builder()
                    .playerId(playerId)
                    .lastFreePackAt(LocalDateTime.now().minusHours(13))
                    .nextFreePackAt(LocalDateTime.now().minusHours(1))
                    .build();
            when(freePackCooldownRepository.findByPlayerId(playerId)).thenReturn(Optional.of(entity));

            assertThat(service.canClaimFreePack(playerId)).isTrue();
        }

        @Test
        @DisplayName("returns false when cooldown is still active")
        void falseWhenCooldownActive() {
            UUID playerId = UUID.randomUUID();
            FreePackCooldownEntity entity = FreePackCooldownEntity.builder()
                    .playerId(playerId)
                    .lastFreePackAt(LocalDateTime.now().minusHours(2))
                    .nextFreePackAt(LocalDateTime.now().plusHours(10))
                    .build();
            when(freePackCooldownRepository.findByPlayerId(playerId)).thenReturn(Optional.of(entity));

            assertThat(service.canClaimFreePack(playerId)).isFalse();
        }
    }

    @Nested
    @DisplayName("registerClaim")
    class RegisterClaim {

        @Test
        @DisplayName("creates new cooldown record when none exists")
        void createsNewRecordWhenNoneExists() {
            UUID playerId = UUID.randomUUID();
            when(freePackCooldownRepository.findByPlayerId(playerId)).thenReturn(Optional.empty());

            service.registerClaim(playerId);

            ArgumentCaptor<FreePackCooldownEntity> captor = ArgumentCaptor.forClass(FreePackCooldownEntity.class);
            verify(freePackCooldownRepository).save(captor.capture());

            FreePackCooldownEntity saved = captor.getValue();
            assertThat(saved.getPlayerId()).isEqualTo(playerId);
            assertThat(saved.getNextFreePackAt()).isAfter(LocalDateTime.now().plusHours(FreePackCooldownServiceImpl.COOLDOWN_HOURS - 1));
        }

        @Test
        @DisplayName("updates existing cooldown record on re-claim")
        void updatesExistingRecord() {
            UUID playerId = UUID.randomUUID();
            FreePackCooldownEntity existing = FreePackCooldownEntity.builder()
                    .playerId(playerId)
                    .lastFreePackAt(LocalDateTime.now().minusHours(13))
                    .nextFreePackAt(LocalDateTime.now().minusHours(1))
                    .build();
            when(freePackCooldownRepository.findByPlayerId(playerId)).thenReturn(Optional.of(existing));

            service.registerClaim(playerId);

            ArgumentCaptor<FreePackCooldownEntity> captor = ArgumentCaptor.forClass(FreePackCooldownEntity.class);
            verify(freePackCooldownRepository).save(captor.capture());

            FreePackCooldownEntity saved = captor.getValue();
            assertThat(saved.getLastFreePackAt()).isAfterOrEqualTo(LocalDateTime.now().minusSeconds(5));
            assertThat(saved.getNextFreePackAt()).isAfter(LocalDateTime.now().plusHours(FreePackCooldownServiceImpl.COOLDOWN_HOURS - 1));
        }
    }

    @Nested
    @DisplayName("getStatus")
    class GetStatus {

        @Test
        @DisplayName("returns available=true and minutesRemaining=0 when no record exists")
        void availableWhenNoRecord() {
            UUID playerId = UUID.randomUUID();
            when(freePackCooldownRepository.findByPlayerId(playerId)).thenReturn(Optional.empty());

            FreePackStatusResponseDto status = service.getStatus(playerId);

            assertThat(status.available()).isTrue();
            assertThat(status.minutesRemaining()).isZero();
            assertThat(status.nextAvailableAt()).isNull();
        }

        @Test
        @DisplayName("returns available=true when cooldown has expired")
        void availableWhenExpired() {
            UUID playerId = UUID.randomUUID();
            FreePackCooldownEntity entity = FreePackCooldownEntity.builder()
                    .playerId(playerId)
                    .lastFreePackAt(LocalDateTime.now().minusHours(13))
                    .nextFreePackAt(LocalDateTime.now().minusMinutes(1))
                    .build();
            when(freePackCooldownRepository.findByPlayerId(playerId)).thenReturn(Optional.of(entity));

            FreePackStatusResponseDto status = service.getStatus(playerId);

            assertThat(status.available()).isTrue();
            assertThat(status.minutesRemaining()).isZero();
            assertThat(status.nextAvailableAt()).isNull();
        }

        @Test
        @DisplayName("returns available=false with positive minutesRemaining when cooldown is active")
        void notAvailableWhenActive() {
            UUID playerId = UUID.randomUUID();
            LocalDateTime nextAt = LocalDateTime.now().plusHours(5);
            FreePackCooldownEntity entity = FreePackCooldownEntity.builder()
                    .playerId(playerId)
                    .lastFreePackAt(LocalDateTime.now().minusHours(7))
                    .nextFreePackAt(nextAt)
                    .build();
            when(freePackCooldownRepository.findByPlayerId(playerId)).thenReturn(Optional.of(entity));

            FreePackStatusResponseDto status = service.getStatus(playerId);

            assertThat(status.available()).isFalse();
            assertThat(status.minutesRemaining()).isGreaterThan(0);
            assertThat(status.nextAvailableAt()).isEqualTo(nextAt);
        }
    }
}
