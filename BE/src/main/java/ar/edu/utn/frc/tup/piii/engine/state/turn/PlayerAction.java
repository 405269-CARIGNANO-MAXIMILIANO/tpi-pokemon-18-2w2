package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;

public class PlayerAction {

    private final ActionTypeEnum actionType;

    public PlayerAction(ActionTypeEnum actionType) {
        if (actionType == null) {
            throw new IllegalArgumentException("ActionType cannot be null");
        }
        this.actionType = actionType;
    }

    public ActionTypeEnum getActionType() {
        return actionType;
    }
}
