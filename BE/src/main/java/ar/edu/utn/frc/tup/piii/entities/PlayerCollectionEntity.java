package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "player_collection",
        uniqueConstraints = @UniqueConstraint(columnNames = {"player_id", "card_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerCollectionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "player_id", nullable = false, updatable = false)
    private UUID playerId;

    @Column(name = "card_id", length = 20, nullable = false, updatable = false)
    private String cardId;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "obtained_at", updatable = false)
    private LocalDateTime obtainedAt;

    @PrePersist
    protected void onCreate() {
        if (obtainedAt == null) {
            obtainedAt = LocalDateTime.now();
        }
    }
}
