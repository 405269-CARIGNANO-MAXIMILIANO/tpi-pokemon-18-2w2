package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.StateSnapshotResponseDto;
import ar.edu.utn.frc.tup.piii.entities.StateSnapshotEntity;
import ar.edu.utn.frc.tup.piii.repositories.StateSnapshotJpaRepository;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import ar.edu.utn.frc.tup.piii.services.StateSnapshotService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Service for managing game state snapshots.
 * Handles GZip compression transparently when state exceeds 10KB.
 * PTCG-60: auto-creates snapshots every N events and on every phase transition.
 */
@Service
@RequiredArgsConstructor
public class StateSnapshotServiceImpl implements StateSnapshotService {

    private static final int COMPRESSION_THRESHOLD_BYTES = 10_240;
    private static final int CURRENT_VERSION = 1;

    @Value("${game.snapshot.frequency:10}")
    private int snapshotFrequency;

    private final StateSnapshotJpaRepository repository;
    private final ObjectMapper objectMapper;
    private final EventStoreService eventStore;

    @Override
    @Transactional
    public StateSnapshotResponseDto saveSnapshot(UUID gameId, JsonNode gameState, Integer sequenceNumber) {
        StateSnapshotEntity entity = new StateSnapshotEntity();
        entity.setGameId(gameId);
        entity.setSequenceNumber(sequenceNumber);
        entity.setVersion(CURRENT_VERSION);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setStateData(serializeState(gameState));
        return toDto(repository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StateSnapshotResponseDto> getLatestSnapshot(UUID gameId) {
        return repository.findLatestByGameId(gameId).map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StateSnapshotResponseDto> getSnapshotsSince(UUID gameId, Integer afterSequence) {
        return repository.findByGameIdAndSequenceNumberGreaterThan(gameId, afterSequence)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public int deleteOldSnapshots(UUID gameId, int keepLast) {
        return repository.deleteOldSnapshots(gameId, keepLast);
    }

    /**
     * Called after each player action. Creates a snapshot every snapshotFrequency events.
     */
    @Override
    @Transactional
    public void onActionCompleted(UUID gameId, Object gameState) {
        Integer lastSeq = eventStore.getLastSequenceNumber(gameId);
        if (lastSeq % snapshotFrequency == 0) {
            JsonNode stateNode = objectMapper.valueToTree(gameState);
            saveSnapshot(gameId, stateNode, lastSeq);
            cleanOldSnapshots(gameId);
        }
    }

    /**
     * Called on every phase transition — always creates a snapshot.
     */
    @Override
    @Transactional
    public void onPhaseTransition(UUID gameId, Object gameState, String phase) {
        Integer lastSeq = eventStore.getLastSequenceNumber(gameId);
        JsonNode stateNode = objectMapper.valueToTree(gameState);
        saveSnapshot(gameId, stateNode, lastSeq);
        cleanOldSnapshots(gameId);
    }

    @Override
    @Async
    public void cleanOldSnapshots(UUID gameId) {
        deleteOldSnapshots(gameId, snapshotFrequency * 2);
    }

    private String serializeState(JsonNode gameState) {
        try {
            String json = objectMapper.writeValueAsString(gameState);
            if (json.getBytes().length > COMPRESSION_THRESHOLD_BYTES) {
                return compress(json);
            }
            return json;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to serialize game state", e);
        }
    }

    private JsonNode deserializeState(String stateData) {
        try {
            JsonNode node = objectMapper.readTree(stateData);
            if (node.has("_compressed") && node.get("_compressed").asBoolean()) {
                return decompress(node.get("data").asText());
            }
            return node;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to deserialize game state", e);
        }
    }

    private String compress(String json) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
            gzip.write(json.getBytes());
        }
        ObjectNode wrapper = objectMapper.createObjectNode();
        wrapper.put("_compressed", true);
        wrapper.put("data", Base64.getEncoder().encodeToString(out.toByteArray()));
        return objectMapper.writeValueAsString(wrapper);
    }

    private JsonNode decompress(String base64Data) throws IOException {
        byte[] compressed = Base64.getDecoder().decode(base64Data);
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            gzip.transferTo(out);
            return objectMapper.readTree(out.toByteArray());
        }
    }

    private StateSnapshotResponseDto toDto(StateSnapshotEntity entity) {
        return StateSnapshotResponseDto.builder()
                .snapshotId(entity.getId())
                .gameId(entity.getGameId())
                .sequenceNumber(entity.getSequenceNumber())
                .gameState(deserializeState(entity.getStateData()))
                .version(entity.getVersion())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
