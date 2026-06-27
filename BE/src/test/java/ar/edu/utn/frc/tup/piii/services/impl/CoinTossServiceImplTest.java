package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.model.DistributionStats;
import ar.edu.utn.frc.tup.piii.entities.CoinTossAuditEntity;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.repositories.CoinTossAuditRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CoinTossServiceImplTest {

    @Mock
    private CoinTossAuditRepository auditRepository;

    @InjectMocks
    private CoinTossServiceImpl service;

    private UUID gameId;

    @BeforeEach
    void setUp() {
        gameId = UUID.randomUUID();
    }

    @Test
    void tossCoinShouldPersistAuditAndReturnResult() {

        when(auditRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        CoinResultEnum result = service.tossCoin();

        assertNotNull(result);

        ArgumentCaptor<List<CoinTossAuditEntity>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(auditRepository).saveAll(captor.capture());

        List<CoinTossAuditEntity> saved = captor.getValue();

        assertEquals(1, saved.size());

        CoinTossAuditEntity entity = saved.get(0);

        assertNull(entity.getGameId());
        assertNotNull(entity.getSeed());
        assertEquals(result.name(), entity.getResult());
        assertEquals(1, entity.getSequenceNumber());
        assertNotNull(entity.getCreatedAt());

        verify(auditRepository, never()).countByGameId(any());
    }

    @Test
    void tossCoinWithGameShouldPersistAuditAndSequence() {

        when(auditRepository.countByGameId(gameId)).thenReturn(7L);
        when(auditRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        CoinResultEnum result = service.tossCoin(gameId);

        assertNotNull(result);

        ArgumentCaptor<List<CoinTossAuditEntity>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(auditRepository).countByGameId(gameId);
        verify(auditRepository).saveAll(captor.capture());

        List<CoinTossAuditEntity> saved = captor.getValue();

        assertEquals(1, saved.size());

        CoinTossAuditEntity entity = saved.get(0);

        assertEquals(gameId, entity.getGameId());
        assertNotNull(entity.getSeed());
        assertEquals(result.name(), entity.getResult());
        assertEquals(8, entity.getSequenceNumber());
        assertNotNull(entity.getCreatedAt());
    }

    @Test
    void tossFairCoinShouldGenerateRequestedAmount() {

        when(auditRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        List<CoinResultEnum> results = service.tossFairCoin(10);

        assertEquals(10, results.size());

        ArgumentCaptor<List<CoinTossAuditEntity>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(auditRepository).saveAll(captor.capture());

        List<CoinTossAuditEntity> entities = captor.getValue();

        assertEquals(10, entities.size());

        for (int i = 0; i < entities.size(); i++) {

            CoinTossAuditEntity entity = entities.get(i);

            assertNull(entity.getGameId());
            assertNotNull(entity.getSeed());
            assertEquals(results.get(i).name(), entity.getResult());
            assertEquals(i + 1, entity.getSequenceNumber());
            assertNotNull(entity.getCreatedAt());
        }
    }

    @Test
    void tossFairCoinWithGameShouldGenerateRequestedAmount() {

        when(auditRepository.countByGameId(gameId)).thenReturn(3L);
        when(auditRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        List<CoinResultEnum> results = service.tossFairCoin(gameId, 5);

        assertEquals(5, results.size());

        ArgumentCaptor<List<CoinTossAuditEntity>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(auditRepository).countByGameId(gameId);
        verify(auditRepository).saveAll(captor.capture());

        List<CoinTossAuditEntity> entities = captor.getValue();

        assertEquals(5, entities.size());

        for (int i = 0; i < entities.size(); i++) {

            CoinTossAuditEntity entity = entities.get(i);

            assertEquals(gameId, entity.getGameId());
            assertNotNull(entity.getSeed());
            assertEquals(results.get(i).name(), entity.getResult());
            assertEquals(4 + i, entity.getSequenceNumber());
            assertNotNull(entity.getCreatedAt());
        }
    }

    @Test
    void getDistributionStatisticsShouldReturnZerosForEmptyList() {

        DistributionStats stats =
                service.getDistributionStatistics(new ArrayList<>());

        assertEquals(0, stats.total());
        assertEquals(0, stats.heads());
        assertEquals(0, stats.tails());
        assertEquals(0.0, stats.headsPct());
        assertEquals(0.0, stats.tailsPct());
        assertEquals(0.0, stats.biasScore());
    }

    @Test
    void getDistributionStatisticsShouldCalculateCorrectly() {

        List<CoinResultEnum> tosses = List.of(
                CoinResultEnum.HEADS,
                CoinResultEnum.HEADS,
                CoinResultEnum.TAILS,
                CoinResultEnum.HEADS
        );

        DistributionStats stats =
                service.getDistributionStatistics(tosses);

        assertEquals(4, stats.total());
        assertEquals(3, stats.heads());
        assertEquals(1, stats.tails());

        assertEquals(75.0, stats.headsPct());
        assertEquals(25.0, stats.tailsPct());
        assertEquals(0.25, stats.biasScore());
    }

    @Test
    void verifyFairnessShouldReturnTrueForGeneratedSequence() {

        when(auditRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        List<CoinResultEnum> results = service.tossFairCoin(20);

        ArgumentCaptor<List<CoinTossAuditEntity>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(auditRepository).saveAll(captor.capture());

        List<CoinTossAuditEntity> saved = captor.getValue();

        String seed = saved.get(0).getSeed();

        assertTrue(service.verifyFairness(seed, results));
    }

    @Test
    void verifyFairnessShouldReturnFalseForModifiedSequence() {

        when(auditRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        List<CoinResultEnum> results = service.tossFairCoin(10);

        ArgumentCaptor<List<CoinTossAuditEntity>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(auditRepository).saveAll(captor.capture());

        String seed = captor.getValue().get(0).getSeed();

        List<CoinResultEnum> modified = new ArrayList<>(results);

        modified.set(
                0,
                modified.get(0) == CoinResultEnum.HEADS
                        ? CoinResultEnum.TAILS
                        : CoinResultEnum.HEADS
        );

        assertFalse(service.verifyFairness(seed, modified));
    }

    @Test
    void verifyFairnessShouldReturnTrueForEmptySequence() {

        assertTrue(service.verifyFairness("seed", List.of()));
    }

    @Test
    void getAuditTrailShouldDelegateToRepository() {

        List<CoinTossAuditEntity> audits = List.of(
                new CoinTossAuditEntity(),
                new CoinTossAuditEntity()
        );

        when(auditRepository.findByGameIdOrderBySequenceNumber(gameId))
                .thenReturn(audits);

        List<CoinTossAuditEntity> result = service.getAuditTrail(gameId);

        assertEquals(audits, result);

        verify(auditRepository).findByGameIdOrderBySequenceNumber(gameId);
    }

    @Test
    void tossFairCoinShouldPersistEveryGeneratedResult() {

        when(auditRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        service.tossFairCoin(15);

        ArgumentCaptor<List<CoinTossAuditEntity>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(auditRepository).saveAll(captor.capture());

        List<CoinTossAuditEntity> entities = captor.getValue();

        assertEquals(15, entities.size());

        String seed = entities.get(0).getSeed();

        for (CoinTossAuditEntity entity : entities) {
            assertEquals(seed, entity.getSeed());
        }
    }

    @Test
    void tossFairCoinWithGameShouldUseSequentialNumbers() {

        when(auditRepository.countByGameId(gameId)).thenReturn(10L);
        when(auditRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        service.tossFairCoin(gameId, 3);

        ArgumentCaptor<List<CoinTossAuditEntity>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(auditRepository).saveAll(captor.capture());

        List<CoinTossAuditEntity> entities = captor.getValue();

        assertEquals(11, entities.get(0).getSequenceNumber());
        assertEquals(12, entities.get(1).getSequenceNumber());
        assertEquals(13, entities.get(2).getSequenceNumber());
    }

    @Test
    void tossCoinShouldGenerateSingleAuditRecord() {

        when(auditRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        service.tossCoin();

        ArgumentCaptor<List<CoinTossAuditEntity>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(auditRepository).saveAll(captor.capture());

        assertEquals(1, captor.getValue().size());
    }

    @Test
    void tossCoinWithGameShouldGenerateSingleAuditRecord() {

        when(auditRepository.countByGameId(gameId)).thenReturn(0L);
        when(auditRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        service.tossCoin(gameId);

        ArgumentCaptor<List<CoinTossAuditEntity>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(auditRepository).saveAll(captor.capture());

        assertEquals(1, captor.getValue().size());
        assertEquals(gameId, captor.getValue().get(0).getGameId());
    }
}