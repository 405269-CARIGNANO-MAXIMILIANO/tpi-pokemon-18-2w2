package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.EnergyValidator;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipelineException;
import ar.edu.utn.frc.tup.piii.engine.chain.InsufficientEnergyException;
import ar.edu.utn.frc.tup.piii.engine.model.StatusEffect;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.DamageType;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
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
        PokemonCard attacker = pokemon(StatusEffect.NONE);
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
        PokemonCard attacker = pokemon(StatusEffect.PARALYZED);
        Attack attack = attack("Tackle", 10);
        AttackContext ctx = context(attacker, attack);

        when(energyValidator.hasEnoughEnergy(attacker, attack)).thenReturn(true);

        assertThatThrownBy(() -> handler.handle(ctx))
            .isInstanceOf(AttackPipelineException.class)
            .hasMessageContaining("PARALYZED");
    }

    @Test
    void asleep_throwsException() {
        PokemonCard attacker = pokemon(StatusEffect.ASLEEP);
        Attack attack = attack("Tackle", 10);
        AttackContext ctx = context(attacker, attack);

        when(energyValidator.hasEnoughEnergy(attacker, attack)).thenReturn(true);

        assertThatThrownBy(() -> handler.handle(ctx))
            .isInstanceOf(AttackPipelineException.class)
            .hasMessageContaining("ASLEEP");
    }

    @Test
    void validAttack_passesThrough() {
        PokemonCard attacker = pokemon(StatusEffect.NONE);
        Attack attack = attack("Tackle", 10);
        AttackContext ctx = context(attacker, attack);

        when(energyValidator.hasEnoughEnergy(attacker, attack)).thenReturn(true);

        AttackContext result = handler.handle(ctx);

        assertThat(result).isSameAs(ctx);
    }

    @Test
    void confusedPokemon_passesThrough_confusionHandledInStep2() {
        PokemonCard attacker = pokemon(StatusEffect.CONFUSED);
        Attack attack = attack("Tackle", 10);
        AttackContext ctx = context(attacker, attack);

        when(energyValidator.hasEnoughEnergy(attacker, attack)).thenReturn(true);

        AttackContext result = handler.handle(ctx);

        assertThat(result).isSameAs(ctx);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private PokemonCard pokemon(StatusEffect status) {
        PokemonCard p = new PokemonCard(
            "p-1", "Charmander", CardType.FIRE, List.of(), false,
            60, List.of(), null, null, PokemonStage.BASIC);
        p.setPrimaryStatus(status);
        return p;
    }

    private Attack attack(String name, int damage) {
        Map<EnergyType, Integer> cost = new EnumMap<>(EnergyType.class);
        cost.put(EnergyType.FIRE, 1);
        return new Attack(name, damage, cost, null, List.of(), DamageType.NORMAL);
    }

    private AttackContext context(PokemonCard attacker, Attack attack) {
        return AttackContext.builder()
            .attacker(attacker)
            .attack(attack)
            .build();
    }
}
