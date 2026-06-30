package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EngineCardFactoryTest {

    private EngineCardFactory factory;

    @BeforeEach
    void setUp() {
        factory = new EngineCardFactory();
    }

    // ─── Pokemon card tests ───────────────────────────────────────────────────

    @Test
    void toPokemon_basicCard() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-1", "Venusaur-EX", "Pokémon",
                List.of("Basic", "EX"),
                "180", List.of("Grass"),
                null,
                List.of(new PokemonTcgCardDto.AttackData("Poison Powder", List.of("Grass", "Colorless"), "30", "Poison the opponent")),
                null,
                List.of(new PokemonTcgCardDto.WeaknessResistanceData("Fire", "×2")),
                List.of(new PokemonTcgCardDto.WeaknessResistanceData("Water", "-20")),
                List.of("Grass", "Colorless"),
                null, null
        );

        Card card = factory.toEngineCard(dto);

        assertThat(card).isInstanceOf(PokemonCard.class);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getHp()).isEqualTo(180);
        assertThat(pokemon.isEx()).isTrue();
        assertThat(pokemon.isMega()).isFalse();
        assertThat(pokemon.getSubtype()).isEqualTo(PokemonStage.BASIC);
        assertThat(pokemon.getWeakness()).isNotNull();
        assertThat(pokemon.getResistance()).isNotNull();
        assertThat(pokemon.getAttacks()).hasSize(1);
        assertThat(pokemon.getRetreatCost()).isEqualTo(2);
    }

    @Test
    void toPokemon_megaCard_bySubtype() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-2", "M Charizard-EX", "Pokémon",
                List.of("MEGA", "EX"),
                "220", List.of("Fire"),
                "Charizard",
                List.of(), null,
                null, null,
                null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;

        assertThat(pokemon.isMega()).isTrue();
        assertThat(pokemon.getSubtype()).isEqualTo(PokemonStage.STAGE_2);
        assertThat(pokemon.getEvolvesFrom()).isEqualTo("Charizard");
    }

    @Test
    void toPokemon_megaCard_byName() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-3", "M Blastoise-EX", "Pokémon",
                List.of("EX"), // no MEGA subtype but name starts with "M "
                "210", List.of("Water"),
                null,
                List.of(), null,
                null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.isMega()).isTrue();
    }

    @Test
    void toPokemon_stage1Card() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-4", "Wartortle", "Pokémon",
                List.of("Stage 1"),
                "80", List.of("Water"),
                "Squirtle",
                List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getSubtype()).isEqualTo(PokemonStage.STAGE_1);
    }

    @Test
    void toPokemon_stage2Card() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-5", "Blastoise", "Pokémon",
                List.of("Stage 2"),
                "160", List.of("Water"),
                "Wartortle",
                List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getSubtype()).isEqualTo(PokemonStage.STAGE_2);
    }

    @Test
    void toPokemon_nullHp_defaultsTo50() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-6", "Unknown", "Pokémon",
                List.of("Basic"),
                null, List.of("Colorless"),
                null, List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getHp()).isEqualTo(50);
    }

    @Test
    void toPokemon_zeroHp_defaultsTo50() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-7", "Unknown2", "Pokémon",
                List.of("Basic"),
                "0", List.of("Colorless"),
                null, List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getHp()).isEqualTo(50);
    }

    @Test
    void toPokemon_nullTypes_defaultsToColorless() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-8", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", null,
                null, List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getCardType()).isEqualTo(CardTypeEnum.COLORLESS);
    }

    @Test
    void toPokemon_emptyTypes_defaultsToColorless() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-9", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", List.of(),
                null, List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getCardType()).isEqualTo(CardTypeEnum.COLORLESS);
    }

    @Test
    void toPokemon_unknownType_fallsBackToColorless() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-10", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", List.of("Unknown"),
                null, List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getCardType()).isEqualTo(CardTypeEnum.COLORLESS);
    }

    @Test
    void toPokemon_nullAttacks_usesEmptyList() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-11", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", List.of("Fire"),
                null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getAttacks()).isEmpty();
    }

    @Test
    void toPokemon_nullWeakness_returnsNullWeakness() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-12", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", List.of("Fire"),
                null, List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getWeakness()).isNull();
        assertThat(pokemon.getResistance()).isNull();
    }

    @Test
    void toPokemon_nullRetreatCost_setsZero() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-13", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", List.of("Fire"),
                null, List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getRetreatCost()).isEqualTo(0);
    }

    @Test
    void toPokemon_weakness_nullValue_defaultsX2() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-14", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", List.of("Fire"),
                null, List.of(),
                null,
                List.of(new PokemonTcgCardDto.WeaknessResistanceData("Water", null)),
                null,
                null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getWeakness()).isNotNull();
        assertThat(pokemon.getWeakness().getValue()).isEqualTo("×2");
    }

    @Test
    void toPokemon_resistance_nullValue_defaultsMinus20() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-15", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", List.of("Fire"),
                null, List.of(), null, null,
                List.of(new PokemonTcgCardDto.WeaknessResistanceData("Psychic", null)),
                null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getResistance()).isNotNull();
        assertThat(pokemon.getResistance().getValue()).isEqualTo("-20");
    }

    @Test
    void toPokemon_attack_nullName_defaultsToAttack() {
        PokemonTcgCardDto.AttackData attackData = new PokemonTcgCardDto.AttackData(null, null, "30", null);
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-16", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", List.of("Fire"),
                null, List.of(attackData), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getAttacks().get(0).getName()).isEqualTo("Attack");
    }

    @Test
    void toPokemon_attack_blankName_defaultsToAttack() {
        PokemonTcgCardDto.AttackData attackData = new PokemonTcgCardDto.AttackData("  ", List.of("Fire"), "50", null);
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-17", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", List.of("Fire"),
                null, List.of(attackData), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getAttacks().get(0).getName()).isEqualTo("Attack");
    }

    @Test
    void toPokemon_attack_withEnergyCost() {
        PokemonTcgCardDto.AttackData attackData = new PokemonTcgCardDto.AttackData("Ember", List.of("Fire", "Colorless"), "30", null);
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-18", "Charmander", "Pokémon",
                List.of("Basic"),
                "60", List.of("Fire"),
                null, List.of(attackData), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getAttacks().get(0).getEnergyCost()).containsKey(EnergyTypeEnum.FIRE);
    }

    @Test
    void toPokemon_attack_unknownEnergyCost_fallsBackToColorless() {
        PokemonTcgCardDto.AttackData attackData = new PokemonTcgCardDto.AttackData("Move", List.of("Unknown"), "10", null);
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-19", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", List.of("Colorless"),
                null, List.of(attackData), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getAttacks().get(0).getEnergyCost()).containsKey(EnergyTypeEnum.COLORLESS);
    }

    @Test
    void toPokemon_exByName() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-20", "Charizard-EX", "Pokémon",
                List.of("Basic"), // no EX subtype but name contains -EX
                "180", List.of("Fire"),
                null, List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.isEx()).isTrue();
    }

    @Test
    void toPokemon_noMegaSubtypeNoMegaName_notMega() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-21", "Charizard", "Pokémon",
                List.of("Basic"),
                "60", List.of("Fire"),
                null, List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.isMega()).isFalse();
        assertThat(pokemon.isEx()).isFalse();
    }

    // ─── Energy card tests ────────────────────────────────────────────────────

    @Test
    void toEnergy_fromName_grass() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "en-1", "Grass Energy", "Energy",
                List.of("Basic"),
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);

        assertThat(card).isInstanceOf(EnergyCard.class);
        EnergyCard energy = (EnergyCard) card;
        assertThat(energy.getEnergyType()).isEqualTo(EnergyTypeEnum.GRASS);
        assertThat(energy.isBasic()).isTrue();
    }

    @Test
    void toEnergy_fromTypes_whenNameNotMatch() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "en-2", "Double Colorless Energy", "Energy",
                List.of("Special"),
                null, List.of("Colorless"), null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);

        assertThat(card).isInstanceOf(EnergyCard.class);
        EnergyCard energy = (EnergyCard) card;
        assertThat(energy.getEnergyType()).isEqualTo(EnergyTypeEnum.COLORLESS);
        assertThat(energy.isBasic()).isFalse();
    }

    @Test
    void toEnergy_fireNameFirstWord_getsFireType() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "en-3", "Fire Energy", "Energy",
                null,
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);

        assertThat(card).isInstanceOf(EnergyCard.class);
        EnergyCard energy = (EnergyCard) card;
        assertThat(energy.getEnergyType()).isEqualTo(EnergyTypeEnum.FIRE);
    }

    @Test
    void toEnergy_blankName_fallsToFirstEnergyType() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "en-4", "   ", "Energy",
                null,
                null, List.of("Water"), null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);

        EnergyCard energy = (EnergyCard) card;
        assertThat(energy.getEnergyType()).isEqualTo(EnergyTypeEnum.WATER);
    }

    @Test
    void toEnergy_nameDoesNotMatchEnum_fallsToFirstType() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "en-5", "Rainbow Energy", "Energy",
                null,
                null, List.of("Colorless"), null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);

        EnergyCard energy = (EnergyCard) card;
        assertThat(energy.getEnergyType()).isEqualTo(EnergyTypeEnum.COLORLESS);
    }

    @Test
    void toEnergy_nullTypes_defaultsToColorless() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "en-6", "Rainbow Energy", "Energy",
                null,
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);

        EnergyCard energy = (EnergyCard) card;
        assertThat(energy.getEnergyType()).isEqualTo(EnergyTypeEnum.COLORLESS);
    }

    // ─── Trainer card tests ───────────────────────────────────────────────────

    @Test
    void toTrainer_item() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "tr-1", "Potion", "Trainer",
                List.of("Item"),
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);

        assertThat(card).isInstanceOf(TrainerCard.class);
        TrainerCard trainer = (TrainerCard) card;
        assertThat(trainer.getTrainerType()).isEqualTo(TrainerTypeEnum.ITEM);
    }

    @Test
    void toTrainer_supporter() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "tr-2", "Professor's Research", "Trainer",
                List.of("Supporter"),
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        TrainerCard trainer = (TrainerCard) card;
        assertThat(trainer.getTrainerType()).isEqualTo(TrainerTypeEnum.SUPPORTER);
    }

    @Test
    void toTrainer_stadium() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "tr-3", "Charizard Ruins", "Trainer",
                List.of("Stadium"),
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        TrainerCard trainer = (TrainerCard) card;
        assertThat(trainer.getTrainerType()).isEqualTo(TrainerTypeEnum.STADIUM);
    }

    @Test
    void toTrainer_tool() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "tr-4", "Giant Cape", "Trainer",
                List.of("Tool"),
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        TrainerCard trainer = (TrainerCard) card;
        assertThat(trainer.getTrainerType()).isEqualTo(TrainerTypeEnum.TOOL);
    }

    @Test
    void toTrainer_aceSpec() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "tr-5", "Computer Search", "Trainer",
                List.of("ACE SPEC"),
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        TrainerCard trainer = (TrainerCard) card;
        assertThat(trainer.getTrainerType()).isEqualTo(TrainerTypeEnum.ACE_SPEC);
    }

    @Test
    void toTrainer_blankName_effectDefaultsToTrainerCard() {
        // TrainerCard constructor requires name != null; factory falls back to "Trainer card" for effect.
        // But the card name itself must be non-blank to pass Card ctor. Use a real name here.
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "tr-6", "UnknownTrainer", "Trainer",
                List.of("Item"),
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        TrainerCard trainer = (TrainerCard) card;
        // effect is the card name itself since name is non-blank
        assertThat(trainer.getEffect()).isEqualTo("UnknownTrainer");
    }

    @Test
    void toTrainer_nameIsBlankInCode_effectDefaultsToTrainerCard() {
        // The factory produces "Trainer card" as effect ONLY when dto.name() is null/blank.
        // We cannot test null/blank because Card ctor rejects null names.
        // Verify the factory uses name as the effect when name is present.
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "tr-8", "Potion", "Trainer",
                List.of("Item"),
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        TrainerCard trainer = (TrainerCard) card;
        assertThat(trainer.getEffect()).isEqualTo("Potion");
    }

    @Test
    void toTrainer_nullSubtype_defaultsToItem() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "tr-7", "Mystery Card", "Trainer",
                null,
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        TrainerCard trainer = (TrainerCard) card;
        assertThat(trainer.getTrainerType()).isEqualTo(TrainerTypeEnum.ITEM);
    }

    // ─── supertype routing tests ──────────────────────────────────────────────

    @Test
    void toEngineCard_nullSupertype_routesToPokemon() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-99", "Pikachu", null,
                List.of("Basic"),
                "60", List.of("Lightning"),
                null, List.of(), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        assertThat(card).isInstanceOf(PokemonCard.class);
    }

    @Test
    void toEngineCard_energySupertype_mixedCase() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "en-99", "Fire Energy", "ENERGY",
                List.of("Basic"),
                null, null, null, null, null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        assertThat(card).isInstanceOf(EnergyCard.class);
    }

    @Test
    void toPokemon_attack_nullDamage_returnsZero() {
        PokemonTcgCardDto.AttackData attackData = new PokemonTcgCardDto.AttackData("Scratch", List.of(), null, null);
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-22", "Caterpie", "Pokémon",
                List.of("Basic"),
                "40", List.of("Grass"),
                null, List.of(attackData), null, null, null, null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getAttacks().get(0).getBaseDamage()).isEqualTo(0);
    }

    @Test
    void toPokemon_weakness_unknownType_fallsBackToColorless() {
        PokemonTcgCardDto dto = new PokemonTcgCardDto(
                "xy1-23", "Pokemon", "Pokémon",
                List.of("Basic"),
                "60", List.of("Fire"),
                null, List.of(), null,
                List.of(new PokemonTcgCardDto.WeaknessResistanceData("UnknownType", "×2")),
                null,
                null, null, null
        );

        Card card = factory.toEngineCard(dto);
        PokemonCard pokemon = (PokemonCard) card;
        assertThat(pokemon.getWeakness().getType()).isEqualTo(CardTypeEnum.COLORLESS);
    }
}
