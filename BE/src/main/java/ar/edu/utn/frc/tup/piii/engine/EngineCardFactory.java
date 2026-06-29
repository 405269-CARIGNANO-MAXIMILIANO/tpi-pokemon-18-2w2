package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.Resistance;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.Weakness;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Minimal converter from the cached pokemontcg.io card DTO to the engine domain model.
 *
 * <p>Scoped to what the XY1 cache provides and what a solo battle needs: it builds Pokémon
 * (with attacks, weakness/resistance, stage, ex/mega), basic Energy and Trainer cards.
 * Unknown energy/card types fall back to {@code COLORLESS}/{@code ITEM} rather than failing.</p>
 */
@Component
public class EngineCardFactory {

    private static final Pattern LEADING_NUMBER = Pattern.compile("\\d+");

    public Card toEngineCard(PokemonTcgCardDto dto) {
        String supertype = dto.supertype() == null ? "" : dto.supertype().toLowerCase();
        if (supertype.contains("energy")) {
            return toEnergy(dto);
        }
        if (supertype.contains("trainer")) {
            return toTrainer(dto);
        }
        return toPokemon(dto);
    }

    private PokemonCard toPokemon(PokemonTcgCardDto dto) {
        int hp = firstNumber(dto.hp(), 50);
        if (hp <= 0) {
            hp = 50;
        }
        CardTypeEnum type = firstCardType(dto.types());
        List<Attack> attacks = dto.attacks() == null ? List.of()
                : dto.attacks().stream().map(this::toAttack).toList();
        Weakness weakness = firstWeakness(dto.weaknesses());
        Resistance resistance = firstResistance(dto.resistances());
        boolean mega = hasSubtype(dto.subtypes(), "MEGA")
                || (dto.name() != null && dto.name().toUpperCase().startsWith("M "));
        boolean ex = hasSubtype(dto.subtypes(), "EX")
                || (dto.name() != null && dto.name().toUpperCase().contains("-EX"));
        PokemonStage stage = parseStage(dto.subtypes(), mega);
        PokemonCard pokemon = new PokemonCard(dto.id(), dto.name(), type, List.<Ability>of(), false,
                hp, attacks, weakness, resistance, stage, ex, mega);
        // retreatCost is a list of energy symbols in the pokemontcg.io DTO; its size is the cost.
        pokemon.setRetreatCost(dto.retreatCost() == null ? 0 : dto.retreatCost().size());
        pokemon.setEvolvesFrom(dto.evolvesFrom());
        return pokemon;
    }

    private Attack toAttack(PokemonTcgCardDto.AttackData a) {
        int damage = firstNumber(a.damage(), 0);
        Map<EnergyTypeEnum, Integer> cost = new EnumMap<>(EnergyTypeEnum.class);
        if (a.cost() != null) {
            for (String c : a.cost()) {
                cost.merge(parseEnergyType(c, EnergyTypeEnum.COLORLESS), 1, Integer::sum);
            }
        }
        String name = (a.name() == null || a.name().isBlank()) ? "Attack" : a.name();
        return new Attack(name, damage, cost, a.text(), List.<StatusEffectEnum>of(), DamageTypeEnum.NORMAL);
    }

    private EnergyCard toEnergy(PokemonTcgCardDto dto) {
        // Basic energy cards carry no "types"; derive the type from the name ("Grass Energy" -> GRASS).
        EnergyTypeEnum type = energyTypeFromName(dto.name());
        if (type == null) {
            type = firstEnergyType(dto.types());
        }
        boolean isBasic = hasSubtype(dto.subtypes(), "Basic");
        return new EnergyCard(dto.id(), dto.name(), List.<Ability>of(), false,
                type, List.of(type), isBasic);
    }

    private EnergyTypeEnum energyTypeFromName(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String firstWord = name.trim().split("\\s+")[0];
        try {
            return EnergyTypeEnum.valueOf(firstWord.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private TrainerCard toTrainer(PokemonTcgCardDto dto) {
        TrainerTypeEnum trainerType = parseTrainerType(dto.subtypes());
        // The card DTO has no trainer rules text; effect must not be blank, so fall back to the name.
        String effect = (dto.name() == null || dto.name().isBlank()) ? "Trainer card" : dto.name();
        return new TrainerCard(dto.id(), dto.name(), List.<Ability>of(), false,
                trainerType, effect, false);
    }

    // ─── Parsing helpers ─────────────────────────────────────────────────────

    private PokemonStage parseStage(List<String> subtypes, boolean mega) {
        if (mega || hasSubtype(subtypes, "Stage 2")) {
            return PokemonStage.STAGE_2;
        }
        if (hasSubtype(subtypes, "Stage 1")) {
            return PokemonStage.STAGE_1;
        }
        return PokemonStage.BASIC;
    }

    private TrainerTypeEnum parseTrainerType(List<String> subtypes) {
        if (hasSubtype(subtypes, "Supporter")) return TrainerTypeEnum.SUPPORTER;
        if (hasSubtype(subtypes, "Stadium")) return TrainerTypeEnum.STADIUM;
        if (hasSubtype(subtypes, "Tool")) return TrainerTypeEnum.TOOL;
        if (hasSubtype(subtypes, "ACE SPEC")) return TrainerTypeEnum.ACE_SPEC;
        return TrainerTypeEnum.ITEM;
    }

    private CardTypeEnum firstCardType(List<String> types) {
        if (types == null || types.isEmpty()) {
            return CardTypeEnum.COLORLESS;
        }
        return parseCardType(types.get(0), CardTypeEnum.COLORLESS);
    }

    private EnergyTypeEnum firstEnergyType(List<String> types) {
        if (types == null || types.isEmpty()) {
            return EnergyTypeEnum.COLORLESS;
        }
        return parseEnergyType(types.get(0), EnergyTypeEnum.COLORLESS);
    }

    private CardTypeEnum parseCardType(String raw, CardTypeEnum fallback) {
        if (raw == null) return fallback;
        try {
            return CardTypeEnum.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    private EnergyTypeEnum parseEnergyType(String raw, EnergyTypeEnum fallback) {
        if (raw == null) return fallback;
        try {
            return EnergyTypeEnum.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    private Weakness firstWeakness(List<PokemonTcgCardDto.WeaknessResistanceData> list) {
        if (list == null || list.isEmpty()) return null;
        PokemonTcgCardDto.WeaknessResistanceData w = list.get(0);
        return new Weakness(parseCardType(w.type(), CardTypeEnum.COLORLESS),
                w.value() == null ? "×2" : w.value());
    }

    private Resistance firstResistance(List<PokemonTcgCardDto.WeaknessResistanceData> list) {
        if (list == null || list.isEmpty()) return null;
        PokemonTcgCardDto.WeaknessResistanceData r = list.get(0);
        return new Resistance(parseCardType(r.type(), CardTypeEnum.COLORLESS),
                r.value() == null ? "-20" : r.value());
    }

    private boolean hasSubtype(List<String> subtypes, String key) {
        return subtypes != null && subtypes.stream()
                .anyMatch(s -> s != null && s.equalsIgnoreCase(key));
    }

    private int firstNumber(String raw, int fallback) {
        if (raw == null) return fallback;
        Matcher m = LEADING_NUMBER.matcher(raw);
        return m.find() ? Integer.parseInt(m.group()) : fallback;
    }
}
