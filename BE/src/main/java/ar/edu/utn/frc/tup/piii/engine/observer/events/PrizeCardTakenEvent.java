package ar.edu.utn.frc.tup.piii.engine.observer.events;

import lombok.Builder;
import lombok.Value;

import java.util.UUID;

/**
 * Published when a player takes one or more prize cards.
 * Contains the player who took the prize and how many prize cards remain.
 */
@Value
@Builder
public class PrizeCardTakenEvent {

    UUID playerId;
    int prizeCardsTaken;
    int prizeCardsRemaining;
}
