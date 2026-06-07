package ar.edu.utn.frc.tup.piii.dtos.common;

import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import lombok.Builder;
import lombok.Value;

import java.util.UUID;

@Value
@Builder
public class EventBatchItem {

    UUID gameId;
    EventTypeEnum eventType;
    Object payload;
}
