package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "free_pack_cooldown")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FreePackCooldownEntity {

    @Id
    @Column(name = "player_id", nullable = false, updatable = false)
    private UUID playerId;

    @Column(name = "last_free_pack_at", nullable = false)
    private LocalDateTime lastFreePackAt;

    @Column(name = "next_free_pack_at", nullable = false)
    private LocalDateTime nextFreePackAt;
}
