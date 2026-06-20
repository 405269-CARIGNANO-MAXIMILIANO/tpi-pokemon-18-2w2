package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;

public class PlayerAction {

    private final ActionTypeEnum actionType;
    private final String attackName;

    public PlayerAction(ActionTypeEnum actionType) {
        if (actionType == null) {
            throw new IllegalArgumentException("ActionType cannot be null");
        }
        this.actionType = actionType;
        this.attackName = null;
    }

    public PlayerAction(ActionTypeEnum actionType, String attackName) {
        if (actionType == null) {
            throw new IllegalArgumentException("ActionType cannot be null");
        }
        this.actionType = actionType;
        this.attackName = attackName;
    }

    public ActionTypeEnum getActionType() { return actionType; }

    /** Name of the attack to use — only set when actionType == USE_ATTACK. */
    public String getAttackName() { return attackName; }

    public boolean hasAttackName() { return attackName != null && !attackName.isBlank(); }
}
