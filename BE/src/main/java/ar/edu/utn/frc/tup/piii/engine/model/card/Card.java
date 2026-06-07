package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.SuperTypeEnum;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public abstract class Card {

    private final String id;
    private final String name;
    private final SuperTypeEnum superType;
    private final CardTypeEnum cardType;
    private final List<Ability> abilities;
    private final boolean shiny;

    protected Card(String id, String name, SuperTypeEnum superType, CardTypeEnum cardType,
                   List<Ability> abilities, boolean shiny) {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(superType, "superType must not be null");
        Objects.requireNonNull(abilities, "abilities must not be null");
        this.id = id;
        this.name = name;
        this.superType = superType;
        this.cardType = cardType;
        this.abilities = Collections.unmodifiableList(abilities);
        this.shiny = shiny;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public SuperTypeEnum getSuperType() { return superType; }
    public CardTypeEnum getCardType() { return cardType; }
    public List<Ability> getAbilities() { return abilities; }
    public boolean isShiny() { return shiny; }
}
