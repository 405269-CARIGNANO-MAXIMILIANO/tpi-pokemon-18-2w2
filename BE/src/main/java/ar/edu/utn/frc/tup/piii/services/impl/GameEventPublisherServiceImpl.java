package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.observer.GameEventPublisherInterface;
import ar.edu.utn.frc.tup.piii.engine.observer.events.AttackEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.DrawCardEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.GameEndEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.PlayCardEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.StatusEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.TurnPhaseEvent;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.events.MissionActionEvent;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GameEventPublisherServiceImpl implements GameEventPublisherInterface {

    private final EventStoreService eventStore;
    private final ApplicationEventPublisher missionEventPublisher;

    @Override
    public void publish(DrawCardEvent event) {
        eventStore.appendEvent(event.gameId(), EventTypeEnum.CARD_DRAWN, event);
    }

    @Override
    public void publish(AttackEvent event) {
        eventStore.appendEvent(event.gameId(), EventTypeEnum.ATTACK_RESOLVED, event);
    }

    @Override
    public void publish(StatusEffectEvent event) {
        eventStore.appendEvent(event.gameId(), EventTypeEnum.STATUS_APPLIED, event);
    }

    @Override
    public void publish(TurnPhaseEvent event) {
        eventStore.appendEvent(event.gameId(), EventTypeEnum.PHASE_CHANGED, event);
    }

    @Override
    public void publish(GameEndEvent event) {
        eventStore.appendEvent(event.gameId(), EventTypeEnum.VICTORY_DECLARED, event);
        missionEventPublisher.publishEvent(new MissionActionEvent(this, event.winnerId(), MissionActionTypeEnum.WIN_GAME, 1));
        missionEventPublisher.publishEvent(new MissionActionEvent(this, event.winnerId(), MissionActionTypeEnum.PLAY_GAME, 1));
        missionEventPublisher.publishEvent(new MissionActionEvent(this, event.loserId(), MissionActionTypeEnum.PLAY_GAME, 1));
    }

    @Override
    public void publish(PlayCardEvent event) {
        eventStore.appendEvent(event.gameId(), EventTypeEnum.POKEMON_PLAYED, event);
    }
}
