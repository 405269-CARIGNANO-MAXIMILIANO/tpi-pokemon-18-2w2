package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerProgressEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlayerProgressRepository extends JpaRepository<PlayerProgressEntity, UUID> {
    Optional<PlayerProgressEntity> findByPlayerId(UUID playerId);
}
