package ar.edu.utn.frc.tup.piii.engine.state.turn;

public class PlayerAction {

    private final ActionType actionType;

    public PlayerAction(ActionType actionType) {
        if (actionType == null) {
            throw new IllegalArgumentException("ActionType cannot be null");
        }
        this.actionType = actionType;
    }

    public ActionType getActionType() {
        return actionType;
    }
}
