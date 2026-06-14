package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.engine.observer.GameEventPublisherInterface;

/**
 * Contract for publishing game events to the event store.
 * Extends the engine-level interface to keep the service layer decoupled from the engine.
 */
public interface GameEventPublisherService extends GameEventPublisherInterface {
}
