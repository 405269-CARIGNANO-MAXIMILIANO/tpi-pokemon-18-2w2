package ar.edu.utn.frc.tup.piii.dtos.common;

import ar.edu.utn.frc.tup.piii.engine.observer.events.EventType;
import lombok.Builder;
import lombok.Value;

import java.util.UUID;

@Value
@Builder
public class EventBatchItem {

    UUID gameId;
    EventType eventType;
    Object payload;
}
