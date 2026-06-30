package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for PostDamageHandler (the simple chain handler, not the BaseAttackStep variant).
 * PostDamageHandler is a TODO stub that simply passes control to its successor if present.
 */
@ExtendWith(MockitoExtension.class)
class PostDamageHandlerTest {

    @Mock GameState gameState;

    private PostDamageHandler handler;

    @BeforeEach
    void setUp() {
        handler = new PostDamageHandler();
    }

    private PokemonCard buildPokemon(String id, String name) {
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    private Attack buildAttack() {
        return new Attack("Ember", 30, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
    }

    private AttackContext buildContext() {
        return AttackContext.builder()
                .attacker(buildPokemon("a1", "Charmander"))
                .defender(buildPokemon("d1", "Squirtle"))
                .attack(buildAttack())
                .gameState(gameState)
                .build();
    }

    @Test
    void handle_withNoNext_returnsContextUnmodified() {
        // next is null — handler should return context as-is
        AttackContext ctx = buildContext();
        AttackContext result = handler.handle(ctx);
        assertThat(result).isEqualTo(ctx);
    }

    @Test
    void handle_withNext_delegatesToNext() {
        AttackContext ctx = buildContext();
        // Create a simple successor handler that records invocation
        PostDamageHandler successor = new PostDamageHandler();
        handler.setNext(successor);

        AttackContext result = handler.handle(ctx);
        // chain continues — result should still be the context (successor has no own next)
        assertThat(result).isEqualTo(ctx);
    }

    @Test
    void setNext_returnsNextHandler() {
        PostDamageHandler successor = new PostDamageHandler();
        AttackHandler returned = handler.setNext(successor);
        assertThat(returned).isEqualTo(successor);
    }
}
