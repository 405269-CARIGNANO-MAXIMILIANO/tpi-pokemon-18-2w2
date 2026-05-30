package ar.edu.utn.frc.tup.piii.engine.model.card;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public abstract class Card {

    private final String id;
    private final String name;
    private final SuperType superType;
    private final CardType cardType;
    private final List<Ability> abilities;
    private final boolean shiny;

    protected Card(String id, String name, SuperType superType, CardType cardType,
                   List<Ability> abilities, boolean shiny) {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(superType, "superType must not be null");
        Objects.requireNonNull(cardType, "cardType must not be null");
        Objects.requireNonNull(abilities, "abilities must not be null");
        this.id = id;
        this.name = name;
        this.superType = superType;
        this.cardType = cardType;
        this.abilities = Collections.unmodifiableList(abilities);
        this.shiny = shiny;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public SuperType getSuperType() {
        return superType;
    }

    public CardType getCardType() {
        return cardType;
    }

    public List<Ability> getAbilities() {
        return abilities;
    }

    public boolean isShiny() {
        return shiny;
    }
}
