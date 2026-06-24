package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.CardCacheEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Spring Data JPA repository for CardCacheEntity.
 */
public interface CardCacheJpaRepository extends JpaRepository<CardCacheEntity, String> {

    /**
     * Searches cached cards by name using a JSONB expression and case-insensitive matching.
     *
     * @param name optional name fragment; null returns all cards
     * @return matching card entities
     */
    @Query(value = """
            SELECT * FROM cards_cache
            WHERE (:name IS NULL OR card_data->>'name' ILIKE CONCAT('%', :name, '%'))
            """, nativeQuery = true)
    List<CardCacheEntity> searchByName(@Param("name") String name);

    @Query(value = """
            SELECT * FROM cards_cache
            WHERE (:name IS NULL OR card_data->>'name' ILIKE CONCAT('%', :name, '%'))
            AND (:type IS NULL OR card_data->>'supertype' ILIKE :type)
            AND (:rarity IS NULL OR card_data->>'rarity' ILIKE :rarity)
            AND (:energyType IS NULL OR (
                jsonb_typeof(card_data->'types') = 'array'
                AND EXISTS (
                    SELECT 1 FROM jsonb_array_elements_text(card_data->'types') t WHERE t ILIKE :energyType
                )
            ))
            LIMIT :size OFFSET :offset
            """, nativeQuery = true)
    List<CardCacheEntity> searchWithFilters(
            @Param("name") String name,
            @Param("type") String type,
            @Param("rarity") String rarity,
            @Param("energyType") String energyType,
            @Param("size") int size,
            @Param("offset") int offset);

    @Query(value = """
            SELECT * FROM cards_cache
            WHERE card_id LIKE CONCAT(:setCode, '-%')
            """, nativeQuery = true)
    List<CardCacheEntity> findBySetCode(@Param("setCode") String setCode);

    @Query(value = "SELECT * FROM cards_cache WHERE expires_at < NOW()", nativeQuery = true)
    List<CardCacheEntity> findExpired();

    @Modifying
    @Query(value = "DELETE FROM cards_cache WHERE etag = :etag", nativeQuery = true)
    int deleteByEtag(@Param("etag") String etag);

    @Modifying
    @Query(value = "UPDATE cards_cache SET expires_at = :newExpiry WHERE expires_at < NOW()", nativeQuery = true)
    int updateExpiredEntries(@Param("newExpiry") java.time.LocalDateTime newExpiry);

    @Modifying
    @Query(value = "DELETE FROM cards_cache WHERE expires_at < NOW()", nativeQuery = true)
    int deleteExpired();
}
