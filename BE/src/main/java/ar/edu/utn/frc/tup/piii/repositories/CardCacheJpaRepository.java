package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.CardCacheEntity;
import org.springframework.data.jpa.repository.JpaRepository;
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
            WHERE card_id LIKE CONCAT(:setCode, '-%')
            """, nativeQuery = true)
    List<CardCacheEntity> findBySetCode(@Param("setCode") String setCode);
}
