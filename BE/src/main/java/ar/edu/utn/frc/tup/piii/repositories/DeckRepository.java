package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link DeckEntity}.
 *
 * <p>Provides standard CRUD operations inherited from {@link JpaRepository}
 * plus custom queries scoped to a specific player.
 */
public interface DeckRepository extends JpaRepository<DeckEntity, UUID> {

    /**
     * Returns all decks that belong to the given player, ordered by creation date descending.
     *
     * @param playerId the UUID of the owning player
     * @return list of decks owned by that player, newest first
     */
    List<DeckEntity> findByPlayerIdOrderByCreatedAtDesc(UUID playerId);

    /**
     * Returns a specific deck only if it belongs to the given player.
     * Prevents players from accessing or modifying each other's decks.
     *
     * @param id       the deck UUID
     * @param playerId the UUID of the requesting player
     * @return the deck if found and owned by the player, empty otherwise
     */
    Optional<DeckEntity> findByIdAndPlayerId(UUID id, UUID playerId);

    /**
     * Counts how many decks a player currently owns.
     * Used to enforce the maximum of 25 decks per player before hitting the DB trigger.
     *
     * @param playerId the UUID of the player
     * @return number of decks owned by the player
     */
    long countByPlayerId(UUID playerId);

    /**
     * Checks whether a player already has a deck with the given name.
     * Deck names must be unique per player.
     *
     * @param playerId the UUID of the player
     * @param name     the deck name to check
     * @return {@code true} if a deck with that name already exists for this player
     */
    @Query("SELECT COUNT(d) > 0 FROM DeckEntity d WHERE d.playerId = :playerId AND LOWER(d.name) = LOWER(:name)")
    boolean existsByPlayerIdAndNameIgnoreCase(@Param("playerId") UUID playerId, @Param("name") String name);

    List<DeckEntity> findByPlayerIdAndIsValid(UUID playerId, boolean isValid);
}
