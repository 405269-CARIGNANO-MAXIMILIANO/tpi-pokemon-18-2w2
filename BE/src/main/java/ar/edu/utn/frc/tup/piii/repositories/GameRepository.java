package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface GameRepository extends JpaRepository<GameEntity, UUID> {

    List<GameEntity> findByPlayer1IdOrPlayer2Id(UUID player1Id, UUID player2Id);

    List<GameEntity> findByPlayer1IdOrPlayer2IdAndGameState(
            UUID player1Id, UUID player2Id, String gameState);
}
