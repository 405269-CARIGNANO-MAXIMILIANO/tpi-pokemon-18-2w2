package ar.edu.utn.frc.tup.piii.events;

import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.UUID;

@Getter
public class MissionActionEvent extends ApplicationEvent {

    private final UUID playerId;
    private final MissionActionTypeEnum actionType;
    private final int delta;
    private final String param;

    public MissionActionEvent(Object source, UUID playerId, MissionActionTypeEnum actionType, int delta) {
        super(source);
        this.playerId = playerId;
        this.actionType = actionType;
        this.delta = delta;
        this.param = null;
    }

    public MissionActionEvent(Object source, UUID playerId, MissionActionTypeEnum actionType,
                              int delta, String param) {
        super(source);
        this.playerId = playerId;
        this.actionType = actionType;
        this.delta = delta;
        this.param = param;
    }
}
