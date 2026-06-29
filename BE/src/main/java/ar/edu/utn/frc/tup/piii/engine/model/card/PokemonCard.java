package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.engine.model.StackableStatus;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.enums.SuperTypeEnum;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class PokemonCard extends Card {

    private final int hp;
    private final List<Attack> attacks;
    private final Weakness weakness;
    private final Resistance resistance;
    private final PokemonStage subtype;
    private final boolean ex;
    private final boolean mega;
    private String evolvesFrom;
    private PokemonCard previousEvolution;
    private StatusEffectEnum primaryStatus = StatusEffectEnum.NONE;
    private Set<StackableStatus> stackableStatuses = EnumSet.noneOf(StackableStatus.class);
    private int damageCounters = 0;
    private int entryTurn = 0;
    private int retreatCost = 0;
    private final List<EnergyCard> attachedEnergies = new ArrayList<>();
    private TrainerCard equippedTool;

    public PokemonCard(String id, String name, CardTypeEnum cardType, List<Ability> abilities,
                       boolean shiny, int hp, List<Attack> attacks,
                       Weakness weakness, Resistance resistance, PokemonStage subtype) {
        this(id, name, cardType, abilities, shiny, hp, attacks, weakness, resistance, subtype, false, false);
    }

    public PokemonCard(String id, String name, CardTypeEnum cardType, List<Ability> abilities,
                       boolean shiny, int hp, List<Attack> attacks,
                       Weakness weakness, Resistance resistance, PokemonStage subtype,
                       boolean ex, boolean mega) {
        super(id, name, SuperTypeEnum.POKEMON, cardType, abilities, shiny);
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
        this.ex = ex;
        this.mega = mega;
    }

    public int getHp() { return hp; }
    public List<Attack> getAttacks() { return attacks; }
    public Weakness getWeakness() { return weakness; }
    public Resistance getResistance() { return resistance; }
    public PokemonStage getSubtype() { return subtype; }
    public boolean isEx() { return ex; }
    public boolean isMega() { return mega; }
    public String getEvolvesFrom() { return evolvesFrom; }
    public void setEvolvesFrom(String evolvesFrom) { this.evolvesFrom = evolvesFrom; }
    public PokemonCard getPreviousEvolution() { return previousEvolution; }
    public void setPreviousEvolution(PokemonCard previous) { this.previousEvolution = previous; }
    public StatusEffectEnum getPrimaryStatus() { return primaryStatus; }
    public void setPrimaryStatus(StatusEffectEnum status) { this.primaryStatus = Objects.requireNonNull(status); }
    public Set<StackableStatus> getStackableStatuses() { return stackableStatuses; }
    public void setStackableStatuses(Set<StackableStatus> statuses) { this.stackableStatuses = Objects.requireNonNull(statuses); }
    public int getDamageCounters() { return damageCounters; }
    public void addDamageCounters(int counters) { this.damageCounters += counters; }
    public int getEntryTurn() { return entryTurn; }
    public void setEntryTurn(int turn) { this.entryTurn = turn; }
    public int getRetreatCost() { return retreatCost; }
    public void setRetreatCost(int retreatCost) { this.retreatCost = Math.max(0, retreatCost); }
    public List<EnergyCard> getAttachedEnergies() { return Collections.unmodifiableList(attachedEnergies); }
    public void attachEnergy(EnergyCard energy) { attachedEnergies.add(Objects.requireNonNull(energy)); }

    public TrainerCard getEquippedTool() { return equippedTool; }

    /** Attaches a Tool to this Pokémon. Returns {@code false} if a tool is already equipped. */
    public boolean equipTool(TrainerCard tool) {
        if (equippedTool != null) return false;
        equippedTool = Objects.requireNonNull(tool);
        return true;
    }

    /** Removes and returns the equipped Tool, or {@code null} if none. */
    public TrainerCard detachTool() {
        TrainerCard t = equippedTool;
        equippedTool = null;
        return t;
    }

    /** Removes up to {@code count} damage counters (floored at 0). */
    public void removeDamageCounters(int count) {
        damageCounters = Math.max(0, damageCounters - count);
    }

    /**
     * Detaches up to {@code count} energy cards (from the oldest attached) and returns them,
     * e.g. to pay a retreat cost. The returned cards must be moved to the discard pile by the caller.
     */
    public List<EnergyCard> detachEnergies(int count) {
        int n = Math.min(Math.max(0, count), attachedEnergies.size());
        List<EnergyCard> removed = new ArrayList<>(attachedEnergies.subList(0, n));
        attachedEnergies.subList(0, n).clear();
        return removed;
    }

    /** Removes a specific energy card by reference. Returns true if it was attached. */
    public boolean detachSpecificEnergy(EnergyCard energy) {
        return attachedEnergies.remove(energy);
    }

    public int getEffectiveHp() {
        return Math.max(0, hp - damageCounters * 10);
    }
}
