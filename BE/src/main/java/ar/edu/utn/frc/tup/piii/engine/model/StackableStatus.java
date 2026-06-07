package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;

public enum StackableStatus {
    BURNED, POISONED;

    public static boolean isStackable(StatusEffectEnum effect) {
        return effect == StatusEffectEnum.BURNED || effect == StatusEffectEnum.POISONED;
    }
}
