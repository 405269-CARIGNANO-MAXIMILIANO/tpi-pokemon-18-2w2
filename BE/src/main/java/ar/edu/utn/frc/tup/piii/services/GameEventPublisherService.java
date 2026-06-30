package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.engine.observer.events.AttackEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.DrawCardEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.GameEndEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.PlayCardEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.StatusEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.TurnPhaseEvent;

public interface GameEventPublisherService {

    void publish(DrawCardEvent event);

    void publish(AttackEvent event);

    void publish(StatusEffectEvent event);

    void publish(TurnPhaseEvent event);

    void publish(GameEndEvent event);

    void publish(PlayCardEvent event);
}
