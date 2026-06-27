package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "mission_templates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MissionTemplateEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    @Column(name = "description", nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", length = 10, nullable = false)
    private MissionCategoryEnum category;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", length = 50, nullable = false)
    private MissionActionTypeEnum actionType;

    @Column(name = "target_value", nullable = false)
    private int targetValue;

    @Column(name = "credits_reward", nullable = false)
    private int creditsReward;

    @Column(name = "exp_reward", nullable = false)
    private int expReward;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;
}
