package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "games")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "player1_id", nullable = false)
    private UUID player1Id;

    @Column(name = "player2_id", nullable = false)
    private UUID player2Id;

    @Column(name = "current_turn_player_id")
    private UUID currentTurnPlayerId;

    @Column(name = "turn_number", nullable = false)
    @Builder.Default
    private int turnNumber = 1;

    @Column(name = "game_state", nullable = false, length = 20)
    @Builder.Default
    private String gameState = "WAITING";

    @Column(name = "player1_points", nullable = false)
    @Builder.Default
    private int player1Points = 0;

    @Column(name = "player2_points", nullable = false)
    @Builder.Default
    private int player2Points = 0;

    @Column(name = "winner_id")
    private UUID winnerId;

    @Column(name = "stadium_card_id", length = 20)
    private String stadiumCardId;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
