package ar.edu.utn.frc.tup.piii.dtos.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Top-level response envelope returned by the Pokemon TCG API v2 /cards endpoint.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PokemonTcgApiResponseDto(
        List<PokemonTcgCardDto> data,
        int totalCount,
        int page,
        int pageSize
) {}
