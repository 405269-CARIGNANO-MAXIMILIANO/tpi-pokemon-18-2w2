package ar.edu.utn.frc.tup.piii.dtos.response;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DistributionStatsDto")
class DistributionStatsDtoTest {

    @Test
    @DisplayName("all-args constructor sets all fields")
    void allArgsConstructor() {
        DistributionStatsDto dto = new DistributionStatsDto(100, 55, 45, 55.0, 45.0, 0.1);
        assertThat(dto.getTotalTosses()).isEqualTo(100);
        assertThat(dto.getHeadsCount()).isEqualTo(55);
        assertThat(dto.getTailsCount()).isEqualTo(45);
        assertThat(dto.getHeadsPercentage()).isEqualTo(55.0);
        assertThat(dto.getTailsPercentage()).isEqualTo(45.0);
        assertThat(dto.getBiasScore()).isEqualTo(0.1);
    }

    @Test
    @DisplayName("equals: reflexive")
    void equalsReflexive() {
        DistributionStatsDto dto = new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0);
        assertThat(dto).isEqualTo(dto);
    }

    @Test
    @DisplayName("equals: null")
    void equalsNull() {
        assertThat(new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0)).isNotEqualTo(null);
    }

    @Test
    @DisplayName("equals: different type")
    void equalsDifferentType() {
        assertThat(new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0)).isNotEqualTo("str");
    }

    @Test
    @DisplayName("equals: equal objects")
    void equalsEqual() {
        DistributionStatsDto a = new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0);
        DistributionStatsDto b = new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0);
        assertThat(a).isEqualTo(b);
    }

    @Test
    @DisplayName("equals: different totalTosses")
    void equalsDifferentTotalTosses() {
        assertThat(new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0))
                .isNotEqualTo(new DistributionStatsDto(20, 5, 5, 50.0, 50.0, 0.0));
    }

    @Test
    @DisplayName("equals: different headsCount")
    void equalsDifferentHeadsCount() {
        assertThat(new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0))
                .isNotEqualTo(new DistributionStatsDto(10, 6, 5, 50.0, 50.0, 0.0));
    }

    @Test
    @DisplayName("equals: different tailsCount")
    void equalsDifferentTailsCount() {
        assertThat(new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0))
                .isNotEqualTo(new DistributionStatsDto(10, 5, 6, 50.0, 50.0, 0.0));
    }

    @Test
    @DisplayName("equals: different headsPercentage")
    void equalsDifferentHeadsPercentage() {
        assertThat(new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0))
                .isNotEqualTo(new DistributionStatsDto(10, 5, 5, 60.0, 50.0, 0.0));
    }

    @Test
    @DisplayName("equals: different biasScore")
    void equalsDifferentBiasScore() {
        assertThat(new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0))
                .isNotEqualTo(new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.5));
    }

    @Test
    @DisplayName("hashCode: consistent")
    void hashCodeConsistent() {
        DistributionStatsDto a = new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0);
        DistributionStatsDto b = new DistributionStatsDto(10, 5, 5, 50.0, 50.0, 0.0);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("toString: contains field values")
    void toStringContainsFields() {
        String str = new DistributionStatsDto(100, 55, 45, 55.0, 45.0, 0.1).toString();
        assertThat(str).contains("100").contains("55").contains("45");
    }

    @Test
    @DisplayName("setters work correctly")
    void setters() {
        DistributionStatsDto dto = new DistributionStatsDto(0, 0, 0, 0.0, 0.0, 0.0);
        dto.setTotalTosses(200);
        dto.setHeadsCount(110);
        dto.setTailsCount(90);
        dto.setHeadsPercentage(55.0);
        dto.setTailsPercentage(45.0);
        dto.setBiasScore(0.1);
        assertThat(dto.getTotalTosses()).isEqualTo(200);
        assertThat(dto.getHeadsCount()).isEqualTo(110);
        assertThat(dto.getTailsCount()).isEqualTo(90);
        assertThat(dto.getHeadsPercentage()).isEqualTo(55.0);
        assertThat(dto.getTailsPercentage()).isEqualTo(45.0);
        assertThat(dto.getBiasScore()).isEqualTo(0.1);
    }
}
