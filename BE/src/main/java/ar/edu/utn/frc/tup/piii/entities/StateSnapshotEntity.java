package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity mapping to the state_snapshots table.
 */
@Data
@Entity
@Table(name = "state_snapshots")
public class StateSnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "game_id", nullable = false)
    private UUID gameId;

    @Column(name = "sequence_number", nullable = false)
    private Integer sequenceNumber;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "state_data", columnDefinition = "jsonb", nullable = false)
    private String stateData;

    @Column(name = "version", nullable = false)
    private Integer version = 1;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
