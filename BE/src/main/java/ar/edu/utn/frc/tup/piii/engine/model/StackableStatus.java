package ar.edu.utn.frc.tup.piii.engine.model;

public enum StackableStatus {
    BURNED, POISONED;

    public static boolean isStackable(StatusEffect effect) {
        return effect == StatusEffect.BURNED || effect == StatusEffect.POISONED;
    }
}
