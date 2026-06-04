package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "missions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MissionsEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private PlayerEntity player;

    @Column(name = "mission_type", nullable = false, length = 50)
    private String missionType;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "target_value", nullable = false)
    private int targetValue;

    @Column(name = "current_value", nullable = false)
    private int currentValue = 0;

    @Column(name = "completed")
    private boolean completed = false;

    @Column(name = "xp_reward", nullable = false)
    private int xpReward;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}
