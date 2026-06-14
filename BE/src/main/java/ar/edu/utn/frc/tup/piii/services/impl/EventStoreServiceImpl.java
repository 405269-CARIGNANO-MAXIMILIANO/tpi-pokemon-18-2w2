package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.common.EventBatchItem;
import ar.edu.utn.frc.tup.piii.entities.GameEventEntity;
import ar.edu.utn.frc.tup.piii.entities.StateSnapshotEntity;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.repositories.GameEventRepository;
import ar.edu.utn.frc.tup.piii.repositories.StateSnapshotJpaRepository;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Append-only event log for game sessions.
 * Thread-safe per game: each gameId gets its own ReentrantLock so concurrent
 * matches never block each other while still guaranteeing sequential sequence numbers.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EventStoreServiceImpl implements EventStoreService {

    private final GameEventRepository gameEventRepository;
    private final StateSnapshotJpaRepository snapshotRepository;
    private final ObjectMapper objectMapper;

    private final ConcurrentHashMap<UUID, ReentrantLock> gameLocks = new ConcurrentHashMap<>();

    @Override
    public GameEventEntity appendEvent(UUID gameId, EventTypeEnum eventType, Object payloadObj) {
        ReentrantLock lock = gameLocks.computeIfAbsent(gameId, id -> new ReentrantLock());
        lock.lock();
        try {
            Integer nextSeq = gameEventRepository
                .findTopByGameIdOrderBySequenceNumberDesc(gameId)
                .map(e -> e.getSequenceNumber() + 1)
                .orElse(1);

            GameEventEntity event = GameEventEntity.builder()
                .gameId(gameId)
                .sequenceNumber(nextSeq)
                .eventType(eventType)
                .payload(toJson(payloadObj))
                .createdAt(LocalDateTime.now())
                .build();

            GameEventEntity saved = gameEventRepository.save(event);
            log.debug("Event appended: game={} seq={} type={}", gameId, nextSeq, eventType);
            return saved;

        } finally {
            lock.unlock();
        }
    }

    @Override
    public List<GameEventEntity> getEventsSince(UUID gameId, Integer fromSequence) {
        return gameEventRepository
            .findByGameIdAndSequenceNumberGreaterThanEqualOrderBySequenceNumberAsc(gameId, fromSequence);
    }

    @Override
    public Optional<StateSnapshotEntity> getLatestSnapshot(UUID gameId) {
        return snapshotRepository.findLatestByGameId(gameId);
    }

    @Override
    public StateSnapshotEntity createSnapshot(UUID gameId, Object state, Integer sequenceNumber) {
        StateSnapshotEntity snapshot = new StateSnapshotEntity();
        snapshot.setGameId(gameId);
        snapshot.setSequenceNumber(sequenceNumber);
        snapshot.setStateData(toJson(state));
        snapshot.setCreatedAt(LocalDateTime.now());
        return snapshotRepository.save(snapshot);
    }

    @Override
    @Transactional
    public List<GameEventEntity> appendEventsBatch(UUID gameId, List<EventBatchItem> items) {
        ReentrantLock lock = gameLocks.computeIfAbsent(gameId, id -> new ReentrantLock());
        lock.lock();
        try {
            Integer baseSeq = gameEventRepository
                .findTopByGameIdOrderBySequenceNumberDesc(gameId)
                .map(e -> e.getSequenceNumber() + 1)
                .orElse(1);

            List<GameEventEntity> events = new ArrayList<>();
            for (int i = 0; i < items.size(); i++) {
                EventBatchItem item = items.get(i);
                events.add(GameEventEntity.builder()
                    .gameId(gameId)
                    .sequenceNumber(baseSeq + i)
                    .eventType(item.getEventType())
                    .payload(toJson(item.getPayload()))
                    .createdAt(LocalDateTime.now())
                    .build());
            }
            return gameEventRepository.saveAll(events);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public Integer getLastSequenceNumber(UUID gameId) {
        return gameEventRepository
            .findTopByGameIdOrderBySequenceNumberDesc(gameId)
            .map(e -> e.getSequenceNumber())
            .orElse(0);
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Failed to serialize payload to JSON", e);
        }
    }
}
