package ar.edu.utn.frc.tup.piii.dtos.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Represents a single card as returned by the Pokemon TCG API v2.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PokemonTcgCardDto(
        String id,
        String name,
        String supertype,
        List<String> subtypes,
        String hp,
        List<String> types,
        String evolvesFrom,
        List<AttackData> attacks,
        List<AbilityData> abilities,
        List<WeaknessResistanceData> weaknesses,
        List<WeaknessResistanceData> resistances,
        List<String> retreatCost,
        String rarity,
        CardImages images
) {

    /** Represents an attack belonging to a Pokemon card. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AttackData(
            String name,
            List<String> cost,
            String damage,
            String text
    ) {}

    /** Represents an ability belonging to a Pokemon card. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AbilityData(
            String name,
            String text,
            String type
    ) {}

    /** Represents a weakness or resistance entry on a Pokemon card. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WeaknessResistanceData(
            String type,
            String value
    ) {}

    /** Holds the small and large image URLs for a card. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CardImages(
            String small,
            String large
    ) {}
}
