package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlayerCollectionRepository extends JpaRepository<PlayerCollectionEntity, UUID> {

    /**
     * Finds a player's collection entry for a specific card.
     */
    Optional<PlayerCollectionEntity> findByPlayerIdAndCardId(UUID playerId, String cardId);

    /**
     * Checks whether a player owns at least one copy of the given card.
     */
    boolean existsByPlayerIdAndCardId(UUID playerId, String cardId);
}
