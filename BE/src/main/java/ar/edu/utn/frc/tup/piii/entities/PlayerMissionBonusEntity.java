package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.MissionBonusStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "player_mission_bonuses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerMissionBonusEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private PlayerEntity player;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", length = 10, nullable = false)
    private MissionCategoryEnum category;

    @Column(name = "cycle_start", nullable = false)
    private LocalDateTime cycleStart;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 10, nullable = false)
    private MissionBonusStatusEnum status = MissionBonusStatusEnum.LOCKED;

    @Column(name = "claimed_at")
    private LocalDateTime claimedAt;
}
