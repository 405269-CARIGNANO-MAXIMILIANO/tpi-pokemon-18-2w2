package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.MissionStatusEnum;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "player_missions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerMissionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private PlayerEntity player;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "template_id", nullable = false)
    private MissionTemplateEntity template;

    @Column(name = "current_progress", nullable = false)
    private int currentProgress = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 15, nullable = false)
    private MissionStatusEnum status = MissionStatusEnum.IN_PROGRESS;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    @Column(name = "cycle_start", nullable = false)
    private LocalDateTime cycleStart;

    @Column(name = "claimed_at")
    private LocalDateTime claimedAt;

    @Column(name = "resolved_param", length = 50)
    private String resolvedParam;

    @PrePersist
    protected void onCreate() {
        assignedAt = LocalDateTime.now();
    }
}
