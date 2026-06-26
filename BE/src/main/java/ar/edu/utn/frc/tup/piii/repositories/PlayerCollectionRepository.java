package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlayerCollectionRepository extends JpaRepository<PlayerCollectionEntity, UUID> {

    List<PlayerCollectionEntity> findByPlayerId(UUID playerId);

    Optional<PlayerCollectionEntity> findByPlayerIdAndCardId(UUID playerId, String cardId);

    boolean existsByPlayerIdAndCardId(UUID playerId, String cardId);
}
