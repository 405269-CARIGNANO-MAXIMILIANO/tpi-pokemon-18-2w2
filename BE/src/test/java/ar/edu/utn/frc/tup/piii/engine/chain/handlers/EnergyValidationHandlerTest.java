package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.EnergyValidator;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipelineException;
import ar.edu.utn.frc.tup.piii.engine.chain.InsufficientEnergyException;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnergyValidationHandlerTest {

    @Mock
    private EnergyValidator energyValidator;

    private EnergyValidationHandler handler;

    @BeforeEach
    void setUp() {
        handler = new EnergyValidationHandler(energyValidator);
    }

    @Test
    void insufficientEnergy_throwsException() {
        PokemonCard attacker = pokemon(StatusEffectEnum.NONE);
        Attack attack = attack("Ember", 30);
        AttackContext ctx = context(attacker, attack);

        when(energyValidator.hasEnoughEnergy(attacker, attack)).thenReturn(false);
        when(energyValidator.getCurrentEnergyTypes(attacker)).thenReturn(Map.of());

        assertThatThrownBy(() -> handler.handle(ctx))
            .isInstanceOf(InsufficientEnergyException.class)
            .hasMessageContaining("Ember");
    }

    @Test
    void paralyzed_throwsException() {
        PokemonCard attacker = pokemon(StatusEffectEnum.PARALYZED);
        Attack attack = attack("Tackle", 10);
        AttackContext ctx = context(attacker, attack);

        when(energyValidator.hasEnoughEnergy(attacker, attack)).thenReturn(true);

        assertThatThrownBy(() -> handler.handle(ctx))
            .isInstanceOf(AttackPipelineException.class)
            .hasMessageContaining("PARALYZED");
    }

    @Test
    void asleep_throwsException() {
        PokemonCard attacker = pokemon(StatusEffectEnum.ASLEEP);
        Attack attack = attack("Tackle", 10);
        AttackContext ctx = context(attacker, attack);

        when(energyValidator.hasEnoughEnergy(attacker, attack)).thenReturn(true);

        assertThatThrownBy(() -> handler.handle(ctx))
            .isInstanceOf(AttackPipelineException.class)
            .hasMessageContaining("ASLEEP");
    }

    @Test
    void validAttack_passesThrough() {
        PokemonCard attacker = pokemon(StatusEffectEnum.NONE);
        Attack attack = attack("Tackle", 10);
        AttackContext ctx = context(attacker, attack);

        when(energyValidator.hasEnoughEnergy(attacker, attack)).thenReturn(true);

        AttackContext result = handler.handle(ctx);

        assertThat(result).isSameAs(ctx);
    }

    @Test
    void confusedPokemon_passesThrough_confusionHandledInStep2() {
        PokemonCard attacker = pokemon(StatusEffectEnum.CONFUSED);
        Attack attack = attack("Tackle", 10);
        AttackContext ctx = context(attacker, attack);

        when(energyValidator.hasEnoughEnergy(attacker, attack)).thenReturn(true);

        AttackContext result = handler.handle(ctx);

        assertThat(result).isSameAs(ctx);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private PokemonCard pokemon(StatusEffectEnum status) {
        PokemonCard p = new PokemonCard(
            "p-1", "Charmander", CardTypeEnum.FIRE, List.of(), false,
            60, List.of(), null, null, PokemonStage.BASIC);
        p.setPrimaryStatus(status);
        return p;
    }

    private Attack attack(String name, int damage) {
        Map<EnergyTypeEnum, Integer> cost = new EnumMap<>(EnergyTypeEnum.class);
        cost.put(EnergyTypeEnum.FIRE, 1);
        return new Attack(name, damage, cost, null, List.of(), DamageTypeEnum.NORMAL);
    }

    private AttackContext context(PokemonCard attacker, Attack attack) {
        return AttackContext.builder()
            .attacker(attacker)
            .attack(attack)
            .build();
    }
}
