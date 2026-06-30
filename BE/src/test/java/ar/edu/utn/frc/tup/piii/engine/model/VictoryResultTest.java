package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.enums.VictoryReasonEnum;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class VictoryResultTest {

    private static final UUID WINNER = UUID.randomUUID();
    private static final UUID LOSER = UUID.randomUUID();

    @Test
    void builder_setsAllFields() {
        VictoryResult result = VictoryResult.builder()
                .winnerId(WINNER)
                .loserId(LOSER)
                .reason(VictoryReasonEnum.PRIZE_CARDS)
                .detail("6 prize cards taken")
                .build();

        assertThat(result.getWinnerId()).isEqualTo(WINNER);
        assertThat(result.getLoserId()).isEqualTo(LOSER);
        assertThat(result.getReason()).isEqualTo(VictoryReasonEnum.PRIZE_CARDS);
        assertThat(result.getDetail()).isEqualTo("6 prize cards taken");
    }

    @Test
    void builder_nullDetail_isAllowed() {
        VictoryResult result = VictoryResult.builder()
                .winnerId(WINNER)
                .loserId(LOSER)
                .reason(VictoryReasonEnum.NO_POKEMON)
                .build();
        assertThat(result.getDetail()).isNull();
    }

    @Test
    void equals_sameValues_areEqual() {
        VictoryResult r1 = VictoryResult.builder()
                .winnerId(WINNER).loserId(LOSER).reason(VictoryReasonEnum.EMPTY_DECK).detail("d").build();
        VictoryResult r2 = VictoryResult.builder()
                .winnerId(WINNER).loserId(LOSER).reason(VictoryReasonEnum.EMPTY_DECK).detail("d").build();
        assertThat(r1).isEqualTo(r2);
        assertThat(r1.hashCode()).isEqualTo(r2.hashCode());
    }

    @Test
    void equals_differentReason_notEqual() {
        VictoryResult r1 = VictoryResult.builder()
                .winnerId(WINNER).loserId(LOSER).reason(VictoryReasonEnum.PRIZE_CARDS).build();
        VictoryResult r2 = VictoryResult.builder()
                .winnerId(WINNER).loserId(LOSER).reason(VictoryReasonEnum.SUDDEN_DEATH).build();
        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void toString_containsFields() {
        VictoryResult result = VictoryResult.builder()
                .winnerId(WINNER).loserId(LOSER).reason(VictoryReasonEnum.PRIZE_CARDS).build();
        assertThat(result.toString()).contains("PRIZE_CARDS");
    }

    @Test
    void equals_sameInstance_isEqual() {
        VictoryResult r = VictoryResult.builder().winnerId(WINNER).build();
        assertThat(r).isEqualTo(r);
    }

    @Test
    void equals_nullAndDifferentType_notEqual() {
        VictoryResult r = VictoryResult.builder().winnerId(WINNER).build();
        assertThat(r).isNotEqualTo(null);
        assertThat(r).isNotEqualTo("string");
    }

    @Test
    void equals_differentWinnerId_notEqual() {
        VictoryResult r1 = VictoryResult.builder().winnerId(WINNER).loserId(LOSER).reason(VictoryReasonEnum.PRIZE_CARDS).detail("d").build();
        VictoryResult r2 = VictoryResult.builder().winnerId(UUID.randomUUID()).loserId(LOSER).reason(VictoryReasonEnum.PRIZE_CARDS).detail("d").build();
        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_differentLoserId_notEqual() {
        VictoryResult r1 = VictoryResult.builder().winnerId(WINNER).loserId(LOSER).reason(VictoryReasonEnum.PRIZE_CARDS).detail("d").build();
        VictoryResult r2 = VictoryResult.builder().winnerId(WINNER).loserId(UUID.randomUUID()).reason(VictoryReasonEnum.PRIZE_CARDS).detail("d").build();
        assertThat(r1).isNotEqualTo(r2);
    }

    @Test
    void equals_differentDetail_notEqual() {
        VictoryResult r1 = VictoryResult.builder().winnerId(WINNER).loserId(LOSER).reason(VictoryReasonEnum.PRIZE_CARDS).detail("d1").build();
        VictoryResult r2 = VictoryResult.builder().winnerId(WINNER).loserId(LOSER).reason(VictoryReasonEnum.PRIZE_CARDS).detail("d2").build();
        assertThat(r1).isNotEqualTo(r2);
    }
}
