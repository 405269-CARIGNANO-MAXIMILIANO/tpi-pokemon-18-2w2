package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.common.EventBatchItem;
import ar.edu.utn.frc.tup.piii.entities.GameEventEntity;
import ar.edu.utn.frc.tup.piii.entities.StateSnapshotEntity;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.repositories.GameEventRepository;
import ar.edu.utn.frc.tup.piii.repositories.StateSnapshotJpaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventStoreServiceImplTest {

    @Mock private GameEventRepository gameEventRepository;
    @Mock private StateSnapshotJpaRepository snapshotRepository;

    private EventStoreServiceImpl service;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final UUID gameId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new EventStoreServiceImpl(gameEventRepository, snapshotRepository, objectMapper);
    }

    // appendEvent — no prior events → sequence starts at 1
    @Test
    void appendEvent_noPriorEvents_startsAtSequence1() {
        when(gameEventRepository.findTopByGameIdOrderBySequenceNumberDesc(gameId))
                .thenReturn(Optional.empty());
        GameEventEntity saved = GameEventEntity.builder()
                .gameId(gameId).sequenceNumber(1).eventType(EventTypeEnum.CARD_DRAWN).build();
        when(gameEventRepository.save(any())).thenReturn(saved);

        GameEventEntity result = service.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, "payload");

        assertThat(result.getSequenceNumber()).isEqualTo(1);
    }

    // appendEvent — prior events exist → increments sequence
    @Test
    void appendEvent_priorEventsExist_incrementsSequence() {
        GameEventEntity existing = GameEventEntity.builder().sequenceNumber(5).build();
        when(gameEventRepository.findTopByGameIdOrderBySequenceNumberDesc(gameId))
                .thenReturn(Optional.of(existing));
        GameEventEntity saved = GameEventEntity.builder()
                .gameId(gameId).sequenceNumber(6).eventType(EventTypeEnum.CARD_DRAWN).build();
        when(gameEventRepository.save(any())).thenReturn(saved);

        GameEventEntity result = service.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, "data");

        assertThat(result.getSequenceNumber()).isEqualTo(6);
    }

    // appendEventsBatch — base sequence from empty → starts at 1
    @Test
    void appendEventsBatch_noExisting_startsAtSequence1() {
        when(gameEventRepository.findTopByGameIdOrderBySequenceNumberDesc(gameId))
                .thenReturn(Optional.empty());
        EventBatchItem item = EventBatchItem.builder()
                .eventType(EventTypeEnum.TURN_STARTED)
                .payload("p")
                .build();
        when(gameEventRepository.saveAll(anyList())).thenReturn(List.of());

        service.appendEventsBatch(gameId, List.of(item));

        verify(gameEventRepository).saveAll(anyList());
    }

    // getLastSequenceNumber — no events → returns 0
    @Test
    void getLastSequenceNumber_noEvents_returnsZero() {
        when(gameEventRepository.findTopByGameIdOrderBySequenceNumberDesc(gameId))
                .thenReturn(Optional.empty());
        assertThat(service.getLastSequenceNumber(gameId)).isEqualTo(0);
    }

    // getLastSequenceNumber — events exist → returns their sequence
    @Test
    void getLastSequenceNumber_eventsExist_returnsLastSeq() {
        GameEventEntity e = GameEventEntity.builder().sequenceNumber(10).build();
        when(gameEventRepository.findTopByGameIdOrderBySequenceNumberDesc(gameId))
                .thenReturn(Optional.of(e));
        assertThat(service.getLastSequenceNumber(gameId)).isEqualTo(10);
    }

    @Test
    void getEventsSince_delegatesToRepository() {
        when(gameEventRepository
                .findByGameIdAndSequenceNumberGreaterThanEqualOrderBySequenceNumberAsc(gameId, 3))
                .thenReturn(List.of());
        service.getEventsSince(gameId, 3);
        verify(gameEventRepository)
                .findByGameIdAndSequenceNumberGreaterThanEqualOrderBySequenceNumberAsc(gameId, 3);
    }

    @Test
    void getLatestSnapshot_delegatesToRepository() {
        when(snapshotRepository.findLatestByGameId(gameId)).thenReturn(Optional.empty());
        assertThat(service.getLatestSnapshot(gameId)).isEmpty();
    }

    @Test
    void createSnapshot_savesAndReturns() {
        StateSnapshotEntity snap = new StateSnapshotEntity();
        when(snapshotRepository.save(any())).thenReturn(snap);
        StateSnapshotEntity result = service.createSnapshot(gameId, "state", 1);
        assertThat(result).isEqualTo(snap);
    }
}
