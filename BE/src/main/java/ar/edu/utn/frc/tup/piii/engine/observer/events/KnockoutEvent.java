package ar.edu.utn.frc.tup.piii.engine.observer.events;

import lombok.Builder;
import lombok.Value;

import java.util.UUID;

/**
 * Published when a Pokemon's damage counters × 10 >= its HP.
 * The opponent takes 1 prize card (or 2 if the knocked-out Pokemon is a Pokemon-EX).
 * The owner must replace it from their Bench. If no Bench Pokemon remains, the owner loses.
 */
@Value
@Builder
public class KnockoutEvent {

    String knockedOutPokemonId;
    String knockedOutPokemonName;
    UUID ownerId;
    int prizeCardsTaken;
}
