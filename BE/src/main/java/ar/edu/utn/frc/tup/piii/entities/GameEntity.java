package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.*;
import ar.edu.utn.frc.tup.piii.enums.GameStatusEnum;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Version
    @Column(name = "version", nullable = false)
    private Integer version;

    @Column(name = "player1_id", nullable = false, updatable = false)
    private UUID player1Id;

    @Column(name = "player2_id", nullable = false, updatable = false)
    private UUID player2Id;

    @Enumerated(EnumType.STRING)
    @Column(name = "game_state", nullable = false, length = 20)
    @Builder.Default
    private GameStatusEnum gameState = GameStatusEnum.WAITING;

    @Column(name = "current_turn_player_id")
    private UUID currentTurnPlayerId;

    @Column(name = "turn_number", nullable = false)
    @Builder.Default
    private Integer turnNumber = 1;

    @Column(name = "player1_points", nullable = false)
    @Builder.Default
    private Integer player1Points = 0;

    @Column(name = "player2_points", nullable = false)
    @Builder.Default
    private Integer player2Points = 0;

    @Column(name = "winner_id")
    private UUID winnerId;

    @Column(name = "stadium_card_id", length = 20)
    private String stadiumCardId;

    @Column(name = "game_mode", nullable = false, length = 20)
    @Builder.Default
    private String gameMode = "CASUAL";

    @Column(name = "player1_deck_id")
    private UUID player1DeckId;

    @Column(name = "player2_deck_id")
    private UUID player2DeckId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
