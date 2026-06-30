package ar.edu.utn.frc.tup.piii.engine.observer.events;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PrizeCardTakenEventTest {

    private final UUID playerId = UUID.randomUUID();

    private PrizeCardTakenEvent build() {
        return PrizeCardTakenEvent.builder()
                .playerId(playerId)
                .prizeCardsTaken(1)
                .prizeCardsRemaining(5)
                .build();
    }

    @Test
    void builder_setsAllFields() {
        PrizeCardTakenEvent e = build();
        assertThat(e.getPlayerId()).isEqualTo(playerId);
        assertThat(e.getPrizeCardsTaken()).isEqualTo(1);
        assertThat(e.getPrizeCardsRemaining()).isEqualTo(5);
    }

    @Test
    void equals_sameObject_returnsTrue() {
        PrizeCardTakenEvent e = build();
        assertThat(e).isEqualTo(e);
    }

    @Test
    void equals_null_returnsFalse() {
        assertThat(build()).isNotEqualTo(null);
    }

    @Test
    void equals_differentType_returnsFalse() {
        assertThat(build()).isNotEqualTo("string");
    }

    @Test
    void equals_equalObjects_returnsTrue() {
        assertThat(build()).isEqualTo(build());
    }

    @Test
    void equals_differentPlayerId_returnsFalse() {
        PrizeCardTakenEvent a = build();
        PrizeCardTakenEvent b = PrizeCardTakenEvent.builder()
                .playerId(UUID.randomUUID())
                .prizeCardsTaken(1)
                .prizeCardsRemaining(5)
                .build();
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void equals_differentTaken_returnsFalse() {
        PrizeCardTakenEvent a = build();
        PrizeCardTakenEvent b = PrizeCardTakenEvent.builder()
                .playerId(playerId)
                .prizeCardsTaken(2)
                .prizeCardsRemaining(5)
                .build();
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void equals_differentRemaining_returnsFalse() {
        PrizeCardTakenEvent a = build();
        PrizeCardTakenEvent b = PrizeCardTakenEvent.builder()
                .playerId(playerId)
                .prizeCardsTaken(1)
                .prizeCardsRemaining(4)
                .build();
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void hashCode_equalObjects_sameHash() {
        assertThat(build().hashCode()).isEqualTo(build().hashCode());
    }

    @Test
    void toString_containsFields() {
        String s = build().toString();
        assertThat(s).contains("prizeCardsTaken").contains("prizeCardsRemaining");
    }
}
