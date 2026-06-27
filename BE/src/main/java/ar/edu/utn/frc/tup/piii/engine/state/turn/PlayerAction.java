package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;

public class PlayerAction {

    private final ActionTypeEnum actionType;
    private final String attackName;
    /** Id of the card played from hand (PLAY_BASIC_POKEMON, ATTACH_ENERGY, EVOLVE_POKEMON, trainers). */
    private final String cardId;
    /** Target Pokémon id: the Pokémon receiving energy/evolution, or the bench Pokémon to retreat to. */
    private final String targetId;

    public PlayerAction(ActionTypeEnum actionType) {
        this(actionType, null, null, null);
    }

    public PlayerAction(ActionTypeEnum actionType, String attackName) {
        this(actionType, attackName, null, null);
    }

    public PlayerAction(ActionTypeEnum actionType, String attackName, String cardId, String targetId) {
        if (actionType == null) {
            throw new IllegalArgumentException("ActionType cannot be null");
        }
        this.actionType = actionType;
        this.attackName = attackName;
        this.cardId = cardId;
        this.targetId = targetId;
    }

    public ActionTypeEnum getActionType() { return actionType; }

    /** Name of the attack to use — only set when actionType == USE_ATTACK. */
    public String getAttackName() { return attackName; }

    public boolean hasAttackName() { return attackName != null && !attackName.isBlank(); }

    public String getCardId() { return cardId; }

    public boolean hasCardId() { return cardId != null && !cardId.isBlank(); }

    public String getTargetId() { return targetId; }

    public boolean hasTargetId() { return targetId != null && !targetId.isBlank(); }
}
