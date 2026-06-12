package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity mapping to the {@code decks} table.
 *
 * <p>Each deck belongs to a player and stores its card list as a JSONB blob,
 * matching the schema created by {@code V5__create_decks.sql}. The database
 * also enforces a maximum of 25 decks per player via a BEFORE INSERT trigger,
 * so the application layer raises the error before reaching the DB when
 * possible.
 *
 * <p>Constraints enforced at DB level:
 * <ul>
 *   <li>{@code card_count = 60} — CHECK constraint</li>
 *   <li>{@code energy_type_count} between 0 and 3 — CHECK constraint</li>
 *   <li>Max 25 decks per player — BEFORE INSERT trigger</li>
 * </ul>
 */
@Entity
@Table(name = "decks")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeckEntity {

    /**
     * Primary key, auto-generated as a random UUID by the database.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /**
     * ID of the player who owns this deck.
     * References {@code players(id)} with ON DELETE CASCADE.
     */
    @Column(name = "player_id", nullable = false, updatable = false)
    private UUID playerId;

    /**
     * Human-readable name for the deck, max 50 characters.
     */
    @Column(name = "name", nullable = false, length = 50)
    private String name;

    /**
     * Full card list serialised as a JSONB array.
     * Each element is a card ID string (e.g. {@code "xy1-6"}).
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "cards", columnDefinition = "jsonb", nullable = false)
    private String cards;

    /**
     * Total number of cards in the deck. Must equal 60.
     * Enforced by both the application {@code DeckValidator} and a DB CHECK constraint.
     */
    @Column(name = "card_count", nullable = false)
    private int cardCount;

    /**
     * Number of distinct energy types present in the deck. Must be between 0 and 3.
     * Enforced by both the application {@code DeckValidator} and a DB CHECK constraint.
     */
    @Column(name = "energy_type_count", nullable = false)
    private int energyTypeCount;

    /**
     * Whether the deck passed all validation rules at the time of last save.
     * A deck can be saved in an invalid state (e.g. while being built) but
     * cannot be used in a game until this flag is {@code true}.
     */
    @Column(name = "is_valid", nullable = false)
    @Builder.Default
    private boolean valid = false;

    /**
     * Timestamp of when the deck was first created. Set once on persist.
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Timestamp of the last update to this deck. Refreshed on every merge.
     */
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Sets {@code createdAt} and {@code updatedAt} before the first insert.
     */
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * Refreshes {@code updatedAt} before every subsequent update.
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
