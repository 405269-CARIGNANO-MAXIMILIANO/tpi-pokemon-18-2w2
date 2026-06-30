package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.observer.events.AttackEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.DrawCardEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.GameEndEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.PlayCardEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.StatusEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.observer.events.TurnPhaseEvent;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.VictoryReasonEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class GameEventPublisherServiceImplTest {

    @Mock
    private EventStoreService eventStore;
    @Mock
    private ApplicationEventPublisher missionEventPublisher;

    @InjectMocks
    private GameEventPublisherServiceImpl service;

    @Test
    void publishDrawCardEventShouldAppendCardDrawnEvent() {

        UUID gameId = UUID.randomUUID();

        DrawCardEvent event = new DrawCardEvent(
                gameId,
                UUID.randomUUID(),
                "card-1"
        );

        service.publish(event);

        verify(eventStore).appendEvent(
                gameId,
                EventTypeEnum.CARD_DRAWN,
                event
        );
    }

    @Test
    void publishAttackEventShouldAppendAttackResolvedEvent() {

        UUID gameId = UUID.randomUUID();

        AttackEvent event = new AttackEvent(
                gameId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Thunderbolt",
                120
        );

        service.publish(event);

        verify(eventStore).appendEvent(
                gameId,
                EventTypeEnum.ATTACK_RESOLVED,
                event
        );
    }

    @Test
    void publishStatusEffectEventShouldAppendStatusAppliedEvent() {

        UUID gameId = UUID.randomUUID();

        StatusEffectEvent event = new StatusEffectEvent(
                gameId,
                UUID.randomUUID(),
                StatusEffectEnum.POISONED,
                true
        );

        service.publish(event);

        verify(eventStore).appendEvent(
                gameId,
                EventTypeEnum.STATUS_APPLIED,
                event
        );
    }

    @Test
    void publishTurnPhaseEventShouldAppendPhaseChangedEvent() {

        UUID gameId = UUID.randomUUID();

        TurnPhaseEvent event = new TurnPhaseEvent(
                gameId,
                UUID.randomUUID(),
                TurnPhaseTypeEnum.DRAW
        );

        service.publish(event);

        verify(eventStore).appendEvent(
                gameId,
                EventTypeEnum.PHASE_CHANGED,
                event
        );
    }

    @Test
    void publishGameEndEventShouldAppendVictoryDeclaredEvent() {

        UUID gameId = UUID.randomUUID();

        GameEndEvent event = new GameEndEvent(
                gameId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                VictoryReasonEnum.PRIZE_CARDS
        );

        service.publish(event);

        verify(eventStore).appendEvent(
                gameId,
                EventTypeEnum.VICTORY_DECLARED,
                event
        );
    }

    @Test
    void publishPlayCardEventShouldAppendPokemonPlayedEvent() {

        UUID gameId = UUID.randomUUID();

        PlayCardEvent event = new PlayCardEvent(
                gameId,
                UUID.randomUUID(),
                "card-99",
                "Pikachu"
        );

        service.publish(event);

        verify(eventStore).appendEvent(
                gameId,
                EventTypeEnum.POKEMON_PLAYED,
                event
        );
    }
}