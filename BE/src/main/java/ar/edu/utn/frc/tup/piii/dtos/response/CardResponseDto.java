package ar.edu.utn.frc.tup.piii.dtos.response;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;

import java.util.List;

/**
 * Public API response DTO representing a cached Pokemon card.
 * Mirrors the external card structure but is decoupled from the upstream API contract.
 */
public record CardResponseDto(
        String id,
        String name,
        String supertype,
        List<String> subtypes,
        String hp,
        List<String> types,
        String evolvesFrom,
        List<PokemonTcgCardDto.AttackData> attacks,
        List<PokemonTcgCardDto.AbilityData> abilities,
        List<PokemonTcgCardDto.WeaknessResistanceData> weaknesses,
        List<PokemonTcgCardDto.WeaknessResistanceData> resistances,
        List<String> retreatCost,
        String rarity,
        PokemonTcgCardDto.CardImages images
) {}
