package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity mapping to the players table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "players")
public class PlayerEntity {

    /**
     * Player unique identifier.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Player username, must be unique.
     */
    @Column(unique = true, nullable = false, length = 50)
    private String username;

    /**
     * BCrypt-hashed password.
     */
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    /**
     * Timestamp of account creation.
     */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /**
     * Flag indicating whether this is the player's first login.
     */
    @Column(name = "first_login")
    private boolean firstLogin;
}
