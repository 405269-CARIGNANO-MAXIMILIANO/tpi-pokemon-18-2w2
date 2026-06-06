package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * JPA entity mapping to the cards_cache table.
 */
@Data
@Entity
@Table(name = "cards_cache")
public class CardCacheEntity {

    @Id
    @Column(name = "card_id", length = 20)
    private String cardId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "card_data", columnDefinition = "jsonb", nullable = false)
    private String cardData;

    @Column(name = "etag", length = 50)
    private String etag;

    @Column(name = "cached_at")
    private LocalDateTime cachedAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
}
