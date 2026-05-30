package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity mapping to the coin_toss_audit table.
 */
@Data
@Entity
@Table(name = "coin_toss_audit")
public class CoinTossAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "game_id")
    private UUID gameId;

    @Column(name = "seed", nullable = false)
    private String seed;

    @Column(name = "result", nullable = false)
    private String result;

    @Column(name = "sequence_number", nullable = false)
    private Integer sequenceNumber;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
