package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.StateSnapshotResponseDto;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contract for managing game state snapshots with optional GZip compression.
 */
public interface StateSnapshotService {

    StateSnapshotResponseDto saveSnapshot(UUID gameId, JsonNode gameState, Integer sequenceNumber);

    Optional<StateSnapshotResponseDto> getLatestSnapshot(UUID gameId);

    List<StateSnapshotResponseDto> getSnapshotsSince(UUID gameId, Integer afterSequence);

    int deleteOldSnapshots(UUID gameId, int keepLast);

    void onActionCompleted(UUID gameId, Object gameState);

    void onPhaseTransition(UUID gameId, Object gameState, String phase);

    void cleanOldSnapshots(UUID gameId);
}
