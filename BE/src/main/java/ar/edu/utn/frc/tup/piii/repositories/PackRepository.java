package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PackEntity;
import ar.edu.utn.frc.tup.piii.enums.PackStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PackRepository extends JpaRepository<PackEntity, UUID> {

    List<PackEntity> findByPlayerIdAndStatusOrderByOpenedAtDesc(UUID playerId, PackStatus status);

    List<PackEntity> findByPlayerIdOrderByOpenedAtDesc(UUID playerId);
}
