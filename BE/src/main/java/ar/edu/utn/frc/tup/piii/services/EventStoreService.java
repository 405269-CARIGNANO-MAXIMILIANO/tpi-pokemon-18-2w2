package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.common.EventBatchItem;
import ar.edu.utn.frc.tup.piii.entities.GameEventEntity;
import ar.edu.utn.frc.tup.piii.entities.StateSnapshotEntity;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contract for the append-only event log for game sessions.
 */
public interface EventStoreService {

    GameEventEntity appendEvent(UUID gameId, EventTypeEnum eventType, Object payloadObj);

    List<GameEventEntity> getEventsSince(UUID gameId, Integer fromSequence);

    Optional<StateSnapshotEntity> getLatestSnapshot(UUID gameId);

    StateSnapshotEntity createSnapshot(UUID gameId, Object state, Integer sequenceNumber);

    List<GameEventEntity> appendEventsBatch(UUID gameId, List<EventBatchItem> items);

    Integer getLastSequenceNumber(UUID gameId);
}
