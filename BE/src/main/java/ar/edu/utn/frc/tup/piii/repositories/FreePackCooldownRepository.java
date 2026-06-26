package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.FreePackCooldownEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface FreePackCooldownRepository extends JpaRepository<FreePackCooldownEntity, UUID> {

    Optional<FreePackCooldownEntity> findByPlayerId(UUID playerId);
}
