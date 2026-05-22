package ar.edu.utn.frc.tup.piii.engine.observer;

/**
 * Observer pattern — publisher side.
 * Publishes game events to all registered listeners (WebSocket handlers).
 * The Game Engine depends on this interface, not on any WebSocket implementation.
 */
public interface GameEventPublisher {

    // TODO: define publish(event) method
}
