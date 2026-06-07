package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "player_progress")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerProgressEntity {
    @Id
    @Column (name = "player_id")
    private UUID playerId;

    @OneToOne (fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "player_id")
    private PlayerEntity player;

    @Column(name = "level", nullable = false)
    private int level = 1;

    @Column(name = "experience", nullable = false)
    private int experience = 0;

    @Column(name = "experience_to_next", nullable = false)
    private int experienceToNext = 100;

    @Column(name = "solo_mode_unlocked")
    private boolean soloModeUnlocked = false;

    @Column(name = "versus_mode_unlocked")
    private boolean versusModeUnlocked = false;

    @Column(name = "trade_unlocked")
    private boolean tradeUnlocked = false;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PreUpdate
    @PrePersist
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
