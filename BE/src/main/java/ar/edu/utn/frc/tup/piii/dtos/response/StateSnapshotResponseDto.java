package ar.edu.utn.frc.tup.piii.dtos.response;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response DTO for a game state snapshot.
 */
@Data
@Builder
public class StateSnapshotResponseDto {

    private UUID snapshotId;
    private UUID gameId;
    private Integer sequenceNumber;
    private JsonNode gameState;
    private Integer version;
    private LocalDateTime createdAt;
}
