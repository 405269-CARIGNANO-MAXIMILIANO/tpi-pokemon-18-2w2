package ar.edu.utn.frc.tup.piii.engine.observer.events;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class KnockoutEventTest {

    private final UUID ownerId = UUID.randomUUID();

    private KnockoutEvent buildEvent() {
        return KnockoutEvent.builder()
                .knockedOutPokemonId("pika-1")
                .knockedOutPokemonName("Pikachu")
                .ownerId(ownerId)
                .prizeCardsTaken(1)
                .build();
    }

    @Test
    void builder_setsAllFields() {
        KnockoutEvent e = buildEvent();
        assertThat(e.getKnockedOutPokemonId()).isEqualTo("pika-1");
        assertThat(e.getKnockedOutPokemonName()).isEqualTo("Pikachu");
        assertThat(e.getOwnerId()).isEqualTo(ownerId);
        assertThat(e.getPrizeCardsTaken()).isEqualTo(1);
    }

    @Test
    void equals_sameObject_returnsTrue() {
        KnockoutEvent e = buildEvent();
        assertThat(e).isEqualTo(e);
    }

    @Test
    void equals_null_returnsFalse() {
        assertThat(buildEvent()).isNotEqualTo(null);
    }

    @Test
    void equals_differentType_returnsFalse() {
        assertThat(buildEvent()).isNotEqualTo("string");
    }

    @Test
    void equals_equalObjects_returnsTrue() {
        KnockoutEvent a = buildEvent();
        KnockoutEvent b = buildEvent();
        assertThat(a).isEqualTo(b);
    }

    @Test
    void equals_differentPokemonId_returnsFalse() {
        KnockoutEvent a = buildEvent();
        KnockoutEvent b = KnockoutEvent.builder()
                .knockedOutPokemonId("other-id")
                .knockedOutPokemonName("Pikachu")
                .ownerId(ownerId)
                .prizeCardsTaken(1)
                .build();
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void equals_differentName_returnsFalse() {
        KnockoutEvent a = buildEvent();
        KnockoutEvent b = KnockoutEvent.builder()
                .knockedOutPokemonId("pika-1")
                .knockedOutPokemonName("Raichu")
                .ownerId(ownerId)
                .prizeCardsTaken(1)
                .build();
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void equals_differentOwnerId_returnsFalse() {
        KnockoutEvent a = buildEvent();
        KnockoutEvent b = KnockoutEvent.builder()
                .knockedOutPokemonId("pika-1")
                .knockedOutPokemonName("Pikachu")
                .ownerId(UUID.randomUUID())
                .prizeCardsTaken(1)
                .build();
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void equals_differentPrizeCards_returnsFalse() {
        KnockoutEvent a = buildEvent();
        KnockoutEvent b = KnockoutEvent.builder()
                .knockedOutPokemonId("pika-1")
                .knockedOutPokemonName("Pikachu")
                .ownerId(ownerId)
                .prizeCardsTaken(2)
                .build();
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void hashCode_equalObjects_sameHash() {
        assertThat(buildEvent().hashCode()).isEqualTo(buildEvent().hashCode());
    }

    @Test
    void toString_containsFields() {
        String s = buildEvent().toString();
        assertThat(s).contains("Pikachu").contains("pika-1");
    }
}
