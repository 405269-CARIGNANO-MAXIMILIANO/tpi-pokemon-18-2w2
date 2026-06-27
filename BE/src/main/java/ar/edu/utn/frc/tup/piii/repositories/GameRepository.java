package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ar.edu.utn.frc.tup.piii.enums.GameStatusEnum;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Transactional(readOnly = true)
public interface GameRepository extends JpaRepository<GameEntity, UUID> {

    @Query("SELECT g FROM GameEntity g WHERE g.player1Id = :playerId OR g.player2Id = :playerId")
    List<GameEntity> findByPlayerId(@Param("playerId") UUID playerId);

    List<GameEntity> findByGameState(GameStatusEnum gameState);

    @Query("SELECT g FROM GameEntity g WHERE (g.player1Id = :playerId OR g.player2Id = :playerId) AND g.gameState = 'ACTIVE'")
    List<GameEntity> findActiveGamesByPlayer(@Param("playerId") UUID playerId);

    @Query("SELECT g FROM GameEntity g WHERE (g.player1Id = :playerId OR g.player2Id = :playerId) "
            + "AND g.gameState IN ('WAITING', 'SETUP', 'ACTIVE') ORDER BY g.createdAt DESC")
    List<GameEntity> findOngoingGamesByPlayer(@Param("playerId") UUID playerId);

    @Query("SELECT g FROM GameEntity g WHERE (g.player1Id = :playerId OR g.player2Id = :playerId) AND g.gameState = 'FINISHED' ORDER BY g.finishedAt DESC")
    Page<GameEntity> findFinishedGamesByPlayer(@Param("playerId") UUID playerId, Pageable pageable);

    @Query("SELECT g FROM GameEntity g WHERE (g.player1Id = :playerId OR g.player2Id = :playerId) ORDER BY g.createdAt DESC LIMIT :limit")
    List<GameEntity> findRecentGames(@Param("playerId") UUID playerId, @Param("limit") int limit);
}
