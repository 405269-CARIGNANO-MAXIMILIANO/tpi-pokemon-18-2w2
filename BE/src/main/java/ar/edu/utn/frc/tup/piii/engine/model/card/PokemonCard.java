package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.engine.model.StatusEffect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class PokemonCard extends Card {

    private final int hp;
    private final List<Attack> attacks;
    private final Weakness weakness;
    private final Resistance resistance;
    private final PokemonStage subtype;
    private StatusEffect statusEffect = StatusEffect.NONE;
    private final List<EnergyCard> attachedEnergies = new ArrayList<>();

    public PokemonCard(String id, String name, CardType cardType, List<Ability> abilities,
                       boolean shiny, int hp, List<Attack> attacks,
                       Weakness weakness, Resistance resistance, PokemonStage subtype) {
        super(id, name, SuperType.POKEMON, cardType, abilities, shiny);
        if (hp <= 0) {
            throw new IllegalArgumentException("hp must be greater than zero");
        }
        Objects.requireNonNull(attacks, "attacks must not be null");
        Objects.requireNonNull(subtype, "subtype must not be null");
        this.hp = hp;
        this.attacks = Collections.unmodifiableList(attacks);
        this.weakness = weakness;
        this.resistance = resistance;
        this.subtype = subtype;
    }

    public int getHp() { return hp; }
    public List<Attack> getAttacks() { return attacks; }
    public Weakness getWeakness() { return weakness; }
    public Resistance getResistance() { return resistance; }
    public PokemonStage getSubtype() { return subtype; }
    public StatusEffect getStatusEffect() { return statusEffect; }
    public void setStatusEffect(StatusEffect statusEffect) { this.statusEffect = Objects.requireNonNull(statusEffect); }
    public List<EnergyCard> getAttachedEnergies() { return Collections.unmodifiableList(attachedEnergies); }
    public void attachEnergy(EnergyCard energy) { attachedEnergies.add(Objects.requireNonNull(energy)); }

    public int getEffectiveHp(int damageDealt) {
        return Math.max(0, hp - damageDealt);
    }

}
