package ar.edu.utn.frc.tup.piii.engine.observer;

import ar.edu.utn.frc.tup.piii.engine.observer.events.AttackEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.DrawCardEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.GameEndEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.PlayCardEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.StatusEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.TurnPhaseEvent;

/**
 * Observer pattern — publisher side.
 * Publishes game events to all registered listeners.
 * The Game Engine depends on this interface, not on any infrastructure implementation.
 */
public interface GameEventPublisherInterface {

    void publish(DrawCardEvent event);

    void publish(AttackEvent event);

    void publish(StatusEffectEvent event);

    void publish(TurnPhaseEvent event);

    void publish(GameEndEvent event);

    void publish(PlayCardEvent event);
}
