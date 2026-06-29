package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ModifierHandlerTest {

    @Mock
    private GameState gameState;

    private ModifierHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ModifierHandler();
    }

    @Test
    void noStadium_passesThrough_withoutModifiers() {
        PokemonCard attacker = pokemon("p-1");
        AttackContext ctx = context(attacker, gameState);

        when(gameState.getPersistentModifiers(attacker.getId())).thenReturn(List.of());

        AttackContext result = handler.handle(ctx);

        assertThat(result.getModifiers()).isEmpty();
    }

    @Test
    void persistentModifier_addedToContext() {
        PokemonCard attacker = pokemon("p-1");
        AttackContext ctx = context(attacker, gameState);
        DamageModifier buff = DamageModifier.flat(20);

        when(gameState.getPersistentModifiers(attacker.getId())).thenReturn(List.of(buff));

        AttackContext result = handler.handle(ctx);

        assertThat(result.getModifiers()).hasSize(1);
        assertThat(result.getModifiers()).contains(buff);
    }

    @Test
    void multipleModifiers_allAddedToContext() {
        PokemonCard attacker = pokemon("p-1");
        AttackContext ctx = context(attacker, gameState);
        DamageModifier buff1 = DamageModifier.flat(20);
        DamageModifier buff2 = DamageModifier.flat(-10);

        when(gameState.getPersistentModifiers(attacker.getId())).thenReturn(List.of(buff1, buff2));

        AttackContext result = handler.handle(ctx);

        assertThat(result.getModifiers()).hasSize(2);
    }

    @Test
    void muscleband_attacker_addsPlus20Modifier() {
        PokemonCard attacker = pokemon("p-1");
        TrainerCard muscleBand = new TrainerCard("t-mb", "Muscle Band", List.of(), false,
                TrainerTypeEnum.TOOL, "Effect", false);
        attacker.equipTool(muscleBand);
        PokemonCard defender = pokemon("p-2");
        AttackContext ctx = contextWithDefender(attacker, defender, gameState);
        when(gameState.getPersistentModifiers(attacker.getId())).thenReturn(List.of());

        AttackContext result = handler.handle(ctx);

        assertThat(result.getModifiers()).hasSize(1);
        // The modifier should add 20 (ATTACKER target)
        java.math.BigDecimal base = java.math.BigDecimal.valueOf(30);
        java.math.BigDecimal applied = result.getModifiers().get(0).apply(base);
        assertThat(applied).isEqualByComparingTo(java.math.BigDecimal.valueOf(50));
        assertThat(result.getModifiers().get(0).getTarget())
                .isEqualTo(DamageModifier.ModifierTarget.ATTACKER);
    }

    @Test
    void hardcharm_defender_addsMinus20DefenderModifier() {
        PokemonCard attacker = pokemon("p-1");
        PokemonCard defender = pokemon("p-2");
        TrainerCard hardCharm = new TrainerCard("t-hc", "Hard Charm", List.of(), false,
                TrainerTypeEnum.TOOL, "Effect", false);
        defender.equipTool(hardCharm);
        AttackContext ctx = contextWithDefender(attacker, defender, gameState);
        when(gameState.getPersistentModifiers(attacker.getId())).thenReturn(List.of());

        AttackContext result = handler.handle(ctx);

        assertThat(result.getModifiers()).hasSize(1);
        assertThat(result.getModifiers().get(0).getTarget())
                .isEqualTo(DamageModifier.ModifierTarget.DEFENDER);
        // Should reduce damage by 20, clamped at 0
        java.math.BigDecimal base = java.math.BigDecimal.valueOf(50);
        java.math.BigDecimal applied = result.getModifiers().get(0).apply(base);
        assertThat(applied).isEqualByComparingTo(java.math.BigDecimal.valueOf(30));
    }

    @Test
    void hardcharm_clampedToZero_whenDamageLessThan20() {
        PokemonCard attacker = pokemon("p-1");
        PokemonCard defender = pokemon("p-2");
        TrainerCard hardCharm = new TrainerCard("t-hc", "Hard Charm", List.of(), false,
                TrainerTypeEnum.TOOL, "Effect", false);
        defender.equipTool(hardCharm);
        AttackContext ctx = contextWithDefender(attacker, defender, gameState);
        when(gameState.getPersistentModifiers(attacker.getId())).thenReturn(List.of());

        AttackContext result = handler.handle(ctx);

        java.math.BigDecimal small = java.math.BigDecimal.valueOf(10);
        java.math.BigDecimal applied = result.getModifiers().get(0).apply(small);
        assertThat(applied).isEqualByComparingTo(java.math.BigDecimal.ZERO);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private PokemonCard pokemon(String id) {
        return new PokemonCard(
            id, "Bulbasaur", CardTypeEnum.GRASS, List.of(), false,
            60, List.of(), null, null, PokemonStage.BASIC);
    }

    private AttackContext context(PokemonCard attacker, GameState gs) {
        Map<EnergyTypeEnum, Integer> cost = new EnumMap<>(EnergyTypeEnum.class);
        cost.put(EnergyTypeEnum.GRASS, 1);
        Attack attack = new Attack("Vine Whip", 10, cost, null, List.of(), DamageTypeEnum.NORMAL);
        return AttackContext.builder()
            .attacker(attacker)
            .attack(attack)
            .gameState(gs)
            .build();
    }

    private AttackContext contextWithDefender(PokemonCard attacker, PokemonCard defender, GameState gs) {
        Map<EnergyTypeEnum, Integer> cost = new EnumMap<>(EnergyTypeEnum.class);
        cost.put(EnergyTypeEnum.GRASS, 1);
        Attack attack = new Attack("Vine Whip", 10, cost, null, List.of(), DamageTypeEnum.NORMAL);
        return AttackContext.builder()
            .attacker(attacker)
            .defender(defender)
            .attack(attack)
            .gameState(gs)
            .build();
    }
}
