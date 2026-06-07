package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for the Player entity.
 */
public interface PlayerRepository extends JpaRepository<PlayerEntity, UUID> {

    /**
     * Finds a player by their username.
     *
     * @param username the player's username
     * @return an Optional containing the player if found
     */
    Optional<PlayerEntity> findByUsername(String username);

    /**
     * Checks whether a player with the given username already exists.
     *
     * @param username the username to check
     * @return true if a player with that username exists
     */
    boolean existsByUsername(String username);
}
