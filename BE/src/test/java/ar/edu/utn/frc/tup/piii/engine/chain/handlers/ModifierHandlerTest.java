package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.DamageType;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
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

    // ── helpers ───────────────────────────────────────────────────────────────

    private PokemonCard pokemon(String id) {
        return new PokemonCard(
            id, "Bulbasaur", CardType.GRASS, List.of(), false,
            60, List.of(), null, null, PokemonStage.BASIC);
    }

    private AttackContext context(PokemonCard attacker, GameState gs) {
        Map<EnergyType, Integer> cost = new EnumMap<>(EnergyType.class);
        cost.put(EnergyType.GRASS, 1);
        Attack attack = new Attack("Vine Whip", 10, cost, null, List.of(), DamageType.NORMAL);
        return AttackContext.builder()
            .attacker(attacker)
            .attack(attack)
            .gameState(gs)
            .build();
    }
}
